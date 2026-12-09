package be.achzak.civicgrant.servicebus;

import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationReference;
import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.notification.application.port.out.NotificationPublisher;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.messaging.servicebus.ServiceBusReceiverClient;
import com.azure.messaging.servicebus.models.ServiceBusReceiveMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.testcontainers.azure.ServiceBusEmulatorContainer;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Notification publisher on Azure Service Bus")
class AzureServiceBusNotificationPublisherTest {

    @Autowired
    private NotificationPublisher publisher;

    @Autowired
    private ServiceBusEmulatorContainer emulator;

    @Test
    @DisplayName("sends the notification as json, with its id as the message id")
    void sendsTheNotificationAsJsonWithItsIdAsTheMessageId() {
        // given
        ApplicantNotification notification = new ApplicantNotification(
                new NotificationId(UUID.fromString("3f0c2a4e-8d1b-4c7a-9e55-1b2c3d4e5f60")),
                NotificationKind.DECISION_AVAILABLE,
                new ApplicationId(UUID.fromString("9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d")),
                new ApplicationReference("CG-2026-000042"),
                new UserId("applicant-1"),
                Language.FR,
                Instant.parse("2026-12-08T09:30:00Z"));

        // when
        publisher.publish(notification);

        // then
        ServiceBusReceivedMessage message = receiveOne();
        assertThat(message.getMessageId()).isEqualTo("3f0c2a4e-8d1b-4c7a-9e55-1b2c3d4e5f60");
        assertThat(message.getContentType()).isEqualTo("application/json");
        assertThat(message.getBody().toString()).isEqualTo("""
                        {"kind":"DECISION_AVAILABLE",\
                        "applicationId":"9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d",\
                        "applicationReference":"CG-2026-000042",\
                        "applicantOid":"applicant-1",\
                        "language":"FR",\
                        "occurredAt":"2026-12-08T09:30:00Z"}""");
    }

    private ServiceBusReceivedMessage receiveOne() {
        try (ServiceBusReceiverClient receiver = new ServiceBusClientBuilder()
                .connectionString(emulator.getConnectionString())
                .receiver()
                .queueName(TestcontainersConfiguration.QUEUE)
                .receiveMode(ServiceBusReceiveMode.RECEIVE_AND_DELETE)
                .buildClient()) {
            List<ServiceBusReceivedMessage> messages =
                    receiver.receiveMessages(1, Duration.ofSeconds(30)).stream().toList();
            assertThat(messages).hasSize(1);
            return messages.getFirst();
        }
    }
}
