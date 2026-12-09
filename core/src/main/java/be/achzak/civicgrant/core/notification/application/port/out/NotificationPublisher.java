package be.achzak.civicgrant.core.notification.application.port.out;

import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;

public interface NotificationPublisher {

    // At least once: a receiver deduplicates on the notification's id.
    void publish(ApplicantNotification notification);
}
