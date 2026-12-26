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
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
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
import org.yaml.snakeyaml.Yaml;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@DisplayName("Notification publisher on Azure Service Bus")
class AzureServiceBusNotificationPublisherTest {

    // Surefire runs in the module's folder; the contract lives next to openapi.yaml.
    private static final Path CONTRACT = Path.of("../api/src/main/openapi/asyncapi.yaml");

    @Autowired
    private NotificationPublisher publisher;

    @Autowired
    private JsonMapper json;

    @Autowired
    private ServiceBusEmulatorContainer emulator;

    @Test
    @DisplayName("sends the contract's example as json, with the notification's id as the message id")
    void sendsTheContractsExampleWithTheNotificationsIdAsTheMessageId() throws IOException {
        // given
        ApplicantNotification notification = new ApplicantNotification(
                new NotificationId(UUID.fromString("3f0c2a4e-8d1b-4c7a-9e55-1b2c3d4e5f60")),
                NotificationKind.DECISION_AVAILABLE,
                new ApplicationId(UUID.fromString("9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d")),
                new ApplicationReference("CG-2026-000042"),
                new UserId("5d7e1c2a-3b4f-4e6d-9a8b-0c1d2e3f4a5b"),
                Language.FR,
                Instant.parse("2026-12-08T09:30:00Z"));

        // when
        publisher.publish(notification);

        // then
        ServiceBusReceivedMessage message = receiveOne();
        assertThat(message.getMessageId()).isEqualTo("3f0c2a4e-8d1b-4c7a-9e55-1b2c3d4e5f60");
        assertThat(message.getContentType()).isEqualTo("application/json");
        assertThat(json.readTree(message.getBody().toBytes())).isEqualTo(theContractsExample());
    }

    @Test
    @DisplayName("sends every kind and language the contract names, and no other")
    void sendsExactlyTheContractsKindsAndLanguages() throws IOException {
        // when
        JsonNode properties = contractAt("/components/schemas/ApplicantNotification/properties");

        // then
        assertThat(NotificationKind.values())
                .extracting(Enum::name)
                .containsExactlyInAnyOrder(json.treeToValue(properties.at("/kind/enum"), String[].class));
        assertThat(Language.values())
                .extracting(Enum::name)
                .containsExactlyInAnyOrder(json.treeToValue(properties.at("/language/enum"), String[].class));
    }

    private JsonNode theContractsExample() throws IOException {
        return contractAt("/components/messages/ApplicantNotification/examples/0/payload");
    }

    private JsonNode contractAt(String pointer) throws IOException {
        try (Reader contract = Files.newBufferedReader(CONTRACT)) {
            JsonNode document = json.valueToTree(new Yaml().load(contract));
            return document.at(pointer);
        }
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
