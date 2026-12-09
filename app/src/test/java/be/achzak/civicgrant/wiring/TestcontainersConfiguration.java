package be.achzak.civicgrant.wiring;

import java.nio.file.Path;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.azure.AzuriteContainer;
import org.testcontainers.azure.ServiceBusEmulatorContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.mssqlserver.MSSQLServerContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    // Surefire runs in the module's folder; the servicebus module and compose.yaml use the same file.
    private static final Path SERVICE_BUS_CONFIG = Path.of("../servicebus/src/test/resources/servicebus-emulator.json");

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresContainer() {
        return new PostgreSQLContainer(DockerImageName.parse("postgres:18"));
    }

    @Bean
    AzuriteContainer azuriteContainer() {
        return new AzuriteContainer(DockerImageName.parse("mcr.microsoft.com/azure-storage/azurite:3.38.0")) {
            @Override
            protected void configure() {
                super.configure();
                // Azurite often learns a Blob API version after the SDK speaks it: SDK updates shouldn't wait.
                withCommand(String.join(" ", getCommandParts()) + " --skipApiVersionCheck");
            }
        };
    }

    @Bean
    DynamicPropertyRegistrar documentStorageProperties(AzuriteContainer azurite) {
        return properties -> {
            properties.add("civicgrant.documents.connection-string", azurite::getConnectionString);
            properties.add("civicgrant.documents.container", () -> "documents-test");
        };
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
    DynamicPropertyRegistrar notificationProperties(ServiceBusEmulatorContainer serviceBusEmulator) {
        return properties -> {
            properties.add("civicgrant.notifications.connection-string", serviceBusEmulator::getConnectionString);
            properties.add("civicgrant.notifications.queue", () -> "applicant-notifications");
        };
    }
}
