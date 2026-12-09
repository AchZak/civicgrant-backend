package be.achzak.civicgrant.servicebus;

import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import java.time.Instant;
import java.util.UUID;

// The message body the notifier reads. Renaming a component changes the wire format.
record NotificationMessage(
        NotificationKind kind,
        UUID applicationId,
        String applicationReference,
        String applicantOid,
        Language language,
        Instant occurredAt) {

    static NotificationMessage from(ApplicantNotification notification) {
        return new NotificationMessage(
                notification.kind(),
                notification.applicationId().value(),
                notification.reference().value(),
                notification.applicant().value(),
                notification.language(),
                notification.occurredAt());
    }
}
