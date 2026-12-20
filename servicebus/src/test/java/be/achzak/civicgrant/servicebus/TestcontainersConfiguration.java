package be.achzak.civicgrant.servicebus;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;
import org.testcontainers.azure.ServiceBusEmulatorContainer;
import org.testcontainers.containers.Network;
import org.testcontainers.mssqlserver.MSSQLServerContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

@TestConfiguration(proxyBeanMethods = false)
class TestcontainersConfiguration {

    static final String QUEUE = "applicant-notifications";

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
                .withConfig(MountableFile.forClasspathResource("servicebus-emulator.json"))
                .withNetwork(serviceBusNetwork)
                .withMsSqlServerContainer(serviceBusDatabase);
    }

    @Bean
    DynamicPropertyRegistrar notificationProperties(ServiceBusEmulatorContainer serviceBusEmulator) {
        return properties -> {
            properties.add("civicgrant.notifications.connection-string", serviceBusEmulator::getConnectionString);
            properties.add("civicgrant.notifications.queue", () -> QUEUE);
        };
    }
}
