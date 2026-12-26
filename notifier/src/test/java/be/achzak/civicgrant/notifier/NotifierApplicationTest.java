package be.achzak.civicgrant.notifier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import be.achzak.civicgrant.notifier.delivery.FakeRecipientDirectory;
import be.achzak.civicgrant.notifier.delivery.RecordingEmailSender;
import be.achzak.civicgrant.notifier.delivery.RecordingEmailSender.SentEmail;
import com.azure.core.util.BinaryData;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.messaging.servicebus.ServiceBusReceiverClient;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import com.azure.messaging.servicebus.models.ServiceBusReceiveMode;
import com.azure.messaging.servicebus.models.SubQueue;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;
import org.testcontainers.azure.ServiceBusEmulatorContainer;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(NotifierTestConfiguration.class)
@DisplayName("Notifier")
class NotifierApplicationTest {

    private static final Duration PATIENCE = Duration.ofSeconds(30);

    @Autowired
    private ServiceBusEmulatorContainer serviceBus;

    @Autowired
    private FakeRecipientDirectory directory;

    @Autowired
    private RecordingEmailSender emails;

    @Autowired
    private HttpClientSettings httpClients;

    @LocalServerPort
    private int port;

    @Nested
    @DisplayName("Settling a message")
    class SettlingAMessage {

        @Test
        @DisplayName("completes a delivered notification, after sending its e-mail once")
        void completesADeliveredNotification() {
            // given
            String applicant = UUID.randomUUID().toString();
            directory.withAddress(applicant, "vzw.de.buurt@example.org");
            UUID notificationId = UUID.randomUUID();

            // when
            send(notificationId, applicant);

            // then
            await().atMost(PATIENCE).until(() -> isGoneFromTheQueue(notificationId));
            assertThat(emails.sentWith(notificationId))
                    .singleElement()
                    .extracting(sent -> sent.email().to())
                    .isEqualTo("vzw.de.buurt@example.org");
        }

        @Test
        @DisplayName("dead-letters at once a notification to an applicant without an address, saying why")
        void deadLettersANotificationToAnApplicantWithoutAnAddress() {
            // given
            String applicant = UUID.randomUUID().toString();
            UUID notificationId = UUID.randomUUID();

            // when
            send(notificationId, applicant);

            // then
            ServiceBusReceivedMessage deadLetter = deadLetterWith(notificationId);
            assertThat(deadLetter.getDeadLetterReason()).isEqualTo("NoEmailAddress");
            assertThat(directory.lookupsOf(applicant)).isEqualTo(1);
            assertThat(emails.sentWith(notificationId)).isEmpty();
        }

        @Test
        @DisplayName("tries again when Graph can't answer, then sends the e-mail once")
        void triesAgainWhenGraphCannotAnswer() {
            // given
            String applicant = UUID.randomUUID().toString();
            directory.withAddress(applicant, "vzw.de.buurt@example.org").failingFirst(1, applicant);
            UUID notificationId = UUID.randomUUID();

            // when
            send(notificationId, applicant);

            // then
            List<SentEmail> sent =
                    await().atMost(PATIENCE).until(() -> emails.sentWith(notificationId), list -> !list.isEmpty());
            assertThat(sent).hasSize(1);
            assertThat(directory.lookupsOf(applicant)).isEqualTo(2);
        }
    }

    @Test
    @DisplayName("doesn't wait forever for Graph")
    void doesNotWaitForeverForGraph() {
        // when
        Duration connectTimeout = httpClients.connectTimeout();
        Duration readTimeout = httpClients.readTimeout();

        // then
        assertThat(connectTimeout).isEqualTo(Duration.ofSeconds(5));
        assertThat(readTimeout).isEqualTo(Duration.ofSeconds(10));
    }

    @Test
    @DisplayName("answers the readiness probe")
    void answersTheReadinessProbe() {
        // when
        ResponseEntity<String> readiness = RestClient.create()
                .get()
                .uri("http://localhost:{port}/actuator/health/readiness", port)
                .retrieve()
                .toEntity(String.class);

        // then
        assertThat(readiness.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(readiness.getBody()).contains("\"status\":\"UP\"");
    }

    private void send(UUID notificationId, String applicant) {
        String body = """
                {"kind":"APPLICATION_RECEIVED","applicationId":"%s","applicationReference":"CG-2026-000042",\
                "applicantOid":"%s","language":"NL","occurredAt":"2026-12-09T08:00:00Z"}""".formatted(UUID.randomUUID(), applicant);
        try (ServiceBusSenderClient sender = clientBuilder()
                .sender()
                .queueName(NotifierTestConfiguration.QUEUE)
                .buildClient()) {
            sender.sendMessage(new ServiceBusMessage(BinaryData.fromString(body))
                    .setMessageId(notificationId.toString())
                    .setContentType("application/json"));
        }
    }

    // Peeking takes no lock, and shows a message as long as it hasn't been settled.
    private boolean isGoneFromTheQueue(UUID notificationId) {
        try (ServiceBusReceiverClient receiver = clientBuilder()
                .receiver()
                .queueName(NotifierTestConfiguration.QUEUE)
                .buildClient()) {
            return receiver.peekMessages(100).stream()
                    .noneMatch(message -> notificationId.toString().equals(message.getMessageId()));
        }
    }

    private ServiceBusReceivedMessage deadLetterWith(UUID notificationId) {
        try (ServiceBusReceiverClient deadLetters = clientBuilder()
                .receiver()
                .queueName(NotifierTestConfiguration.QUEUE)
                .subQueue(SubQueue.DEAD_LETTER_QUEUE)
                .receiveMode(ServiceBusReceiveMode.RECEIVE_AND_DELETE)
                .buildClient()) {
            List<ServiceBusReceivedMessage> found = new ArrayList<>();
            await().atMost(PATIENCE).until(() -> {
                deadLetters.receiveMessages(20, Duration.ofSeconds(2)).stream()
                        .filter(message -> notificationId.toString().equals(message.getMessageId()))
                        .forEach(found::add);
                return !found.isEmpty();
            });
            return found.getFirst();
        }
    }

    private ServiceBusClientBuilder clientBuilder() {
        return new ServiceBusClientBuilder().connectionString(serviceBus.getConnectionString());
    }
}
