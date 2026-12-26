package be.achzak.civicgrant.servicebus;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

// Either an emulator connection string (local, tests) or a namespace with the identity's client id (Azure).
@ConfigurationProperties("civicgrant.notifications")
record AzureServiceBusProperties(
        @Nullable String namespace,
        String queue,
        @Nullable String clientId,
        @Nullable String connectionString) {

    AzureServiceBusProperties {
        if (!StringUtils.hasText(queue)) {
            throw new IllegalStateException("civicgrant.notifications.queue must be set");
        }
        if (!StringUtils.hasText(connectionString)
                && !(StringUtils.hasText(namespace) && StringUtils.hasText(clientId))) {
            throw new IllegalStateException(
                    "Set civicgrant.notifications.namespace and client-id (Azure), or connection-string (emulator)");
        }
    }

    boolean usesEmulator() {
        return StringUtils.hasText(connectionString);
    }
}
