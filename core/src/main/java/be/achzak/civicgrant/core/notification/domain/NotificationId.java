package be.achzak.civicgrant.core.notification.domain;

import java.util.Objects;
import java.util.UUID;

public record NotificationId(UUID value) {

    public NotificationId {
        Objects.requireNonNull(value, "value");
    }

    public static NotificationId generate() {
        return new NotificationId(UUID.randomUUID());
    }
}
