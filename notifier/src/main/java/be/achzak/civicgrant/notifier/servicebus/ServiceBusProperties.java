package be.achzak.civicgrant.notifier.servicebus;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

// Either an emulator connection string (tests) or a namespace, read with the notifier's identity (Azure).
@ConfigurationProperties("civicgrant.notifier.service-bus")
record ServiceBusProperties(
        @Nullable String namespace, String queue, @Nullable String connectionString) {

    ServiceBusProperties {
        if (!StringUtils.hasText(queue)) {
            throw new IllegalStateException("civicgrant.notifier.service-bus.queue must be set");
        }
        if (!StringUtils.hasText(namespace) && !StringUtils.hasText(connectionString)) {
            throw new IllegalStateException(
                    "Set civicgrant.notifier.service-bus.namespace (Azure) or connection-string (emulator)");
        }
    }

    boolean usesEmulator() {
        return StringUtils.hasText(connectionString);
    }
}
