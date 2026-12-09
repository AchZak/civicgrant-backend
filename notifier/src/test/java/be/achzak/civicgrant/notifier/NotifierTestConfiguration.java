package be.achzak.civicgrant.notifier;

import be.achzak.civicgrant.notifier.delivery.FakeRecipientDirectory;
import be.achzak.civicgrant.notifier.delivery.RecordingEmailSender;
import java.nio.file.Path;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.azure.ServiceBusEmulatorContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.mssqlserver.MSSQLServerContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
class NotifierTestConfiguration {

    static final String QUEUE = "applicant-notifications";

    // Surefire runs in the module's folder; the servicebus module and compose.yaml use the same file.
    private static final Path SERVICE_BUS_CONFIG = Path.of("../servicebus/src/test/resources/servicebus-emulator.json");

    @Bean
    @Primary
    FakeRecipientDirectory fakeRecipientDirectory() {
        return new FakeRecipientDirectory();
    }

    @Bean
    @Primary
    RecordingEmailSender recordingEmailSender() {
        return new RecordingEmailSender();
    }

    @Bean
    Network serviceBusNetwork() {
        return Network.newNetwork();
    }

    @Bean
    MSSQLServerContainer serviceBusDatabase(Network serviceBusNetwork) {
        return new MSSQLServerContainer(DockerImageName.parse("mcr.microsoft.com/mssql/server:2025-CU9-ubuntu-24.04"))
                .acceptLicense()
                .withNetwork(serviceBusNetwork);
    }

    @Bean
    ServiceBusEmulatorContainer serviceBusEmulator(Network serviceBusNetwork, MSSQLServerContainer serviceBusDatabase) {
        return new ServiceBusEmulatorContainer(
                        DockerImageName.parse("mcr.microsoft.com/azure-messaging/servicebus-emulator:2.0.1"))
                .acceptLicense()
                .withConfig(MountableFile.forHostPath(SERVICE_BUS_CONFIG))
                .withNetwork(serviceBusNetwork)
                .withMsSqlServerContainer(serviceBusDatabase);
    }

    @Bean
    DynamicPropertyRegistrar serviceBusProperties(ServiceBusEmulatorContainer serviceBusEmulator) {
        return properties -> {
            properties.add(
                    "civicgrant.notifier.service-bus.connection-string", serviceBusEmulator::getConnectionString);
            properties.add("civicgrant.notifier.service-bus.queue", () -> QUEUE);
        };
    }
}
