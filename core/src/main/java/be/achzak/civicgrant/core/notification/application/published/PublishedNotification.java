package be.achzak.civicgrant.core.notification.application.published;

import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import java.time.Instant;

public record PublishedNotification(NotificationKind kind, Instant publishedAt) {}
