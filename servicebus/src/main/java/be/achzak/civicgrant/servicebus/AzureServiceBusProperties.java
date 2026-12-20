package be.achzak.civicgrant.servicebus;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;

// Either an emulator connection string (local, tests) or a namespace with the identity's client id (Azure).
@ConfigurationProperties("civicgrant.notifications")
record AzureServiceBusProperties(
        @Nullable String namespace,
        String queue,
        @Nullable String clientId,
        @Nullable String connectionString) {

    AzureServiceBusProperties {
        if (isBlank(queue)) {
            throw new IllegalStateException("civicgrant.notifications.queue must be set");
        }
        if (isBlank(connectionString) && (isBlank(namespace) || isBlank(clientId))) {
            throw new IllegalStateException(
                    "Set civicgrant.notifications.namespace and client-id (Azure), or connection-string (emulator)");
        }
    }

    boolean usesEmulator() {
        return !isBlank(connectionString);
    }

    private static boolean isBlank(@Nullable String value) {
        return value == null || value.isBlank();
    }
}
