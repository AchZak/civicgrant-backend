package be.achzak.civicgrant.wiring;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.wiring.WiringFixtures.DECISION_MAKER;
import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ApproveApplicationCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ApproveApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.support.TransactionTemplate;

@WiringTest
@DisplayName("Applicant notification wiring")
class NotificationWiringTest {

    private static final Actor APPLICANT = new Actor(new UserId("applicant-1"), Set.of(Role.APPLICANT));

    @Autowired
    private ApproveApplicationUseCase approveApplication;

    @Autowired
    private TransactionTemplate transactions;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private WiringFixtures fixtures;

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
        approveApplication.approve(
                new ApproveApplicationCommand(id, euros("6000.00"), "Het project versterkt de buurt.", DECISION_MAKER));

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
}
