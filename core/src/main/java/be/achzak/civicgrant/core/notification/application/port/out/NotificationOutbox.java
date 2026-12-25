package be.achzak.civicgrant.core.notification.application.port.out;

import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.notification.application.published.PublishedNotification;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface NotificationOutbox {

    void add(ApplicantNotification notification);

    // Oldest first. Holds them until the caller's transaction ends; another caller skips them meanwhile.
    List<ApplicantNotification> claimUnpublished(int limit);

    void markPublished(NotificationId id, Instant publishedAt);

    // When the oldest unpublished one was queued; empty when all of them are published.
    Optional<Instant> unpublishedSince();

    List<PublishedNotification> findPublishedAbout(ApplicationId applicationId);
}
