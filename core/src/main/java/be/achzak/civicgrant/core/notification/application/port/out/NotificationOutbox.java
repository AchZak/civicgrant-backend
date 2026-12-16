package be.achzak.civicgrant.core.notification.application.port.out;

import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.notification.application.published.PublishedNotification;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import java.time.Instant;
import java.util.List;

public interface NotificationOutbox {

    void add(ApplicantNotification notification);

    // Oldest first. Holds them until the caller's transaction ends; another caller skips them meanwhile.
    List<ApplicantNotification> claimUnpublished(int limit);

    void markPublished(NotificationId id, Instant publishedAt);

    List<PublishedNotification> findPublishedAbout(ApplicationId applicationId);
}
