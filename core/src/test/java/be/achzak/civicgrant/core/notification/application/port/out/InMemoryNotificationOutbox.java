package be.achzak.civicgrant.core.notification.application.port.out;

import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.notification.application.published.PublishedNotification;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import java.time.Instant;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryNotificationOutbox implements NotificationOutbox {

    private final Map<NotificationId, ApplicantNotification> notifications = new LinkedHashMap<>();
    private final Map<NotificationId, Instant> publishedAt = new HashMap<>();

    public InMemoryNotificationOutbox(ApplicantNotification... notifications) {
        for (ApplicantNotification notification : notifications) {
            add(notification);
        }
    }

    @Override
    public void add(ApplicantNotification notification) {
        notifications.put(notification.id(), notification);
    }

    // No lock to hold in memory: the claim is SQL, tested in persistence.
    @Override
    public List<ApplicantNotification> claimUnpublished(int limit) {
        return notifications.values().stream()
                .filter(notification -> !publishedAt.containsKey(notification.id()))
                .limit(limit)
                .toList();
    }

    @Override
    public void markPublished(NotificationId id, Instant publishedAt) {
        if (!notifications.containsKey(id) || this.publishedAt.putIfAbsent(id, publishedAt) != null) {
            throw new IllegalStateException("No unpublished notification " + id.value());
        }
    }

    @Override
    public Optional<Instant> unpublishedSince() {
        return notifications.values().stream()
                .filter(notification -> !publishedAt.containsKey(notification.id()))
                .map(ApplicantNotification::occurredAt)
                .min(Comparator.naturalOrder());
    }

    @Override
    public List<PublishedNotification> findPublishedAbout(ApplicationId applicationId) {
        return notifications.values().stream()
                .filter(notification -> notification.applicationId().equals(applicationId))
                .filter(notification -> publishedAt.containsKey(notification.id()))
                .map(notification -> new PublishedNotification(notification.kind(), publishedAt.get(notification.id())))
                .toList();
    }
}
