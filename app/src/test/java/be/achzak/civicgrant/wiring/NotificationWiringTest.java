package be.achzak.civicgrant.wiring;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.wiring.WiringFixtures.DECISION_MAKER;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import be.achzak.civicgrant.core.audit.application.port.in.HistoryEntry;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryStep;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryQuery;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryUseCase;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ApproveApplicationCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ApproveApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.messaging.servicebus.ServiceBusReceiverClient;
import com.azure.messaging.servicebus.models.ServiceBusReceiveMode;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.config.FixedDelayTask;
import org.springframework.scheduling.config.ScheduledTask;
import org.springframework.scheduling.config.ScheduledTaskHolder;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.azure.ServiceBusEmulatorContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@WiringTest
@DisplayName("Applicant notification wiring")
class NotificationWiringTest {

    private static final Actor APPLICANT = new Actor(new UserId("applicant-1"), Set.of(Role.APPLICANT));
    private static final Duration PATIENCE = Duration.ofSeconds(30);

    @Autowired
    private ApproveApplicationUseCase approveApplication;

    @Autowired
    private ListApplicationHistoryUseCase listApplicationHistory;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private WiringFixtures fixtures;

    @Autowired
    private ServiceBusEmulatorContainer serviceBus;

    @Autowired
    private ScheduledTaskHolder scheduler;

    @Autowired
    private JsonMapper json;

    @Nested
    @DisplayName("Writing to the outbox")
    class WritingToTheOutbox {

        @Test
        @DisplayName("writes one notification to the applicant when they submit, none for creating or attaching")
        void writesOneNotificationWhenTheApplicantSubmits() {
            // when
            ApplicationId id = fixtures.aSubmittedApplication("NBH-NOTIFY-1", "0433000674", APPLICANT);

            // then
            assertThat(notificationsOf(id))
                    .containsExactly(new StoredNotification("APPLICATION_RECEIVED", "applicant-1", "NL"));
        }

        @Test
        @DisplayName("writes a notification to the applicant, not the decision maker, when the application is approved")
        void writesANotificationToTheApplicantWhenApproved() {
            // given
            ApplicationId id = fixtures.anAssessedApplication("NBH-NOTIFY-2", "0433000773");

            // when
            approveApplication.approve(new ApproveApplicationCommand(
                    id, euros("6000.00"), "Het project versterkt de buurt.", DECISION_MAKER));

            // then
            assertThat(notificationsOf(id))
                    .containsExactly(
                            new StoredNotification("APPLICATION_RECEIVED", "applicant-1", "NL"),
                            new StoredNotification("DECISION_AVAILABLE", "applicant-1", "NL"));
        }

        @Test
        @DisplayName("writes nothing for an approval that is rolled back")
        void writesNothingForAnApprovalThatIsRolledBack() {
            // given
            ApplicationId id = fixtures.anAssessedApplication("NBH-NOTIFY-3", "0433000872");

            // when
            transactions.executeWithoutResult(transaction -> {
                approveApplication.approve(new ApproveApplicationCommand(
                        id, euros("6000.00"), "Het project versterkt de buurt.", DECISION_MAKER));
                transaction.setRollbackOnly();
            });

            // then
            assertThat(notificationsOf(id))
                    .containsExactly(new StoredNotification("APPLICATION_RECEIVED", "applicant-1", "NL"));
        }
    }

    @Nested
    @DisplayName("Relaying to Service Bus")
    class RelayingToServiceBus {

        @Test
        @DisplayName("sends a submission's notification once it's committed, with the outbox id as the message id")
        void sendsASubmissionsNotificationOnceCommitted() {
            // given
            // The sweep would send it too: only a send before the next sweep proves the after-commit relay.
            Instant nextSweep = await().atMost(PATIENCE)
                    .until(
                            theSweep()::nextExecution,
                            next -> next != null && next.isAfter(Instant.now().plusSeconds(10)));

            // when
            ApplicationId id = fixtures.aSubmittedApplication("NBH-NOTIFY-4", "0433000971", APPLICANT);

            // then
            Published published = awaitPublished(id);
            assertThat(published.at()).isBefore(nextSweep);
            ServiceBusReceivedMessage message = messageAbout(id);
            assertThat(message.getMessageId()).isEqualTo(published.id().toString());
            assertThat(json.readTree(message.getBody().toBytes()).get("kind").asString())
                    .isEqualTo("APPLICATION_RECEIVED");
        }

        @Test
        @DisplayName("sweeps every minute, sending what is still unpublished")
        void sweepsEveryMinuteSendingWhatIsStillUnpublished() {
            // given
            ApplicationId id = new ApplicationId(UUID.randomUUID());
            UUID notificationId = anUnpublishedNotificationAbout(id);
            FixedDelayTask sweep = (FixedDelayTask) theSweep().getTask();

            // when
            sweep.getRunnable().run();

            // then
            assertThat(sweep.getIntervalDuration()).isEqualTo(Duration.ofMinutes(1));
            assertThat(awaitPublished(id).id()).isEqualTo(notificationId);
            assertThat(messageAbout(id).getMessageId()).isEqualTo(notificationId.toString());
        }

        @Test
        @DisplayName("shows the receipt e-mail in the application's history once it's relayed")
        void showsTheReceiptEmailInTheHistoryOnceRelayed() {
            // given
            ApplicationId id = fixtures.aSubmittedApplication("NBH-NOTIFY-5", "0433001070", APPLICANT);
            Instant publishedAt = awaitPublished(id).at();

            // when
            List<HistoryEntry> history = listApplicationHistory.list(new ListApplicationHistoryQuery(id, APPLICANT));

            // then
            assertThat(history)
                    .extracting(HistoryEntry::step)
                    .containsExactly(HistoryStep.CREATED, HistoryStep.SUBMITTED, HistoryStep.RECEIPT_EMAILED);
            assertThat(history.getLast().occurredAt()).isEqualTo(publishedAt);
        }

        private UUID anUnpublishedNotificationAbout(ApplicationId id) {
            UUID notificationId = UUID.randomUUID();
            jdbc.sql("""
                            INSERT INTO civicgrant.outbox_message
                                (id, kind, grant_application_id, application_reference, applicant_oid, language, occurred_at)
                            VALUES (:id, 'APPLICATION_RECEIVED', :applicationId, 'CG-2026-999999', 'applicant-1', 'FR', :occurredAt)
                            """)
                    .param("id", notificationId)
                    .param("applicationId", id.value())
                    .param("occurredAt", OffsetDateTime.of(2026, 12, 9, 8, 0, 0, 0, ZoneOffset.UTC))
                    .update();
            return notificationId;
        }

        private ScheduledTask theSweep() {
            return scheduler.getScheduledTasks().stream()
                    .filter(scheduled -> scheduled.getTask().toString().endsWith("OutboxRelay.sweep"))
                    .findFirst()
                    .orElseThrow();
        }

        private Published awaitPublished(ApplicationId id) {
            return await().atMost(PATIENCE)
                    .until(() -> publishedAbout(id), published -> published.size() == 1)
                    .getFirst();
        }

        private List<Published> publishedAbout(ApplicationId id) {
            return jdbc.sql("""
                            SELECT id, published_at
                            FROM civicgrant.outbox_message
                            WHERE grant_application_id = :id AND published_at IS NOT NULL
                            """)
                    .param("id", id.value())
                    .query((row, number) -> new Published(
                            row.getObject("id", UUID.class),
                            row.getObject("published_at", OffsetDateTime.class).toInstant()))
                    .list();
        }

        // Other tests' messages are on the same queue: they're received and dropped on the way.
        private ServiceBusReceivedMessage messageAbout(ApplicationId id) {
            try (ServiceBusReceiverClient receiver = new ServiceBusClientBuilder()
                    .connectionString(serviceBus.getConnectionString())
                    .receiver()
                    .queueName("applicant-notifications")
                    .receiveMode(ServiceBusReceiveMode.RECEIVE_AND_DELETE)
                    .buildClient()) {
                List<ServiceBusReceivedMessage> found = new ArrayList<>();
                await().atMost(PATIENCE).until(() -> {
                    receiver.receiveMessages(20, Duration.ofSeconds(2)).stream()
                            .filter(message -> isAbout(message, id))
                            .forEach(found::add);
                    return !found.isEmpty();
                });
                return found.getFirst();
            }
        }

        private boolean isAbout(ServiceBusReceivedMessage message, ApplicationId id) {
            JsonNode body = json.readTree(message.getBody().toBytes());
            return id.value().toString().equals(body.get("applicationId").asString());
        }
    }

    private List<StoredNotification> notificationsOf(ApplicationId id) {
        return jdbc.sql("""
                        SELECT kind, applicant_oid, language
                        FROM civicgrant.outbox_message
                        WHERE grant_application_id = :id
                        ORDER BY occurred_at
                        """)
                .param("id", id.value())
                .query((row, number) -> new StoredNotification(
                        row.getString("kind"), row.getString("applicant_oid"), row.getString("language")))
                .list();
    }

    private record StoredNotification(String kind, String applicantOid, String language) {}

    private record Published(UUID id, Instant at) {}
}
