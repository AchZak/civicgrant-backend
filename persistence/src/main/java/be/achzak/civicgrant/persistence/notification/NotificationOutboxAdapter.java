package be.achzak.civicgrant.persistence.notification;

import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationReference;
import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import be.achzak.civicgrant.core.notification.application.published.PublishedNotification;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class NotificationOutboxAdapter implements NotificationOutbox {

    private final JdbcClient jdbc;

    @Override
    public void add(ApplicantNotification notification) {
        jdbc.sql("""
                        INSERT INTO outbox_message
                            (id, kind, grant_application_id, application_reference, applicant_oid, language, occurred_at)
                        VALUES (:id, :kind, :applicationId, :reference, :applicant, :language, :occurredAt)
                        """)
                .param("id", notification.id().value())
                .param("kind", notification.kind().name())
                .param("applicationId", notification.applicationId().value())
                .param("reference", notification.reference().value())
                .param("applicant", notification.applicant().value())
                .param("language", notification.language().name())
                .param("occurredAt", utc(notification.occurredAt()))
                .update();
    }

    // Without a transaction the lock would end with the statement, and two relays could publish the same row.
    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public List<ApplicantNotification> claimUnpublished(int limit) {
        return jdbc.sql("""
                        SELECT id, kind, grant_application_id, application_reference, applicant_oid, language,
                               occurred_at
                        FROM outbox_message
                        WHERE published_at IS NULL
                        ORDER BY occurred_at, id
                        LIMIT :limit
                        FOR UPDATE SKIP LOCKED
                        """)
                .param("limit", limit)
                .query((row, number) -> notification(row))
                .list();
    }

    @Override
    public void markPublished(NotificationId id, Instant publishedAt) {
        int marked = jdbc.sql("""
                        UPDATE outbox_message SET published_at = :publishedAt
                        WHERE id = :id AND published_at IS NULL
                        """)
                .param("publishedAt", utc(publishedAt))
                .param("id", id.value())
                .update();
        if (marked == 0) {
            throw new IllegalStateException("No unpublished notification " + id.value());
        }
    }

    @Override
    public Optional<Instant> unpublishedSince() {
        return jdbc.sql("""
                        SELECT occurred_at
                        FROM outbox_message
                        WHERE published_at IS NULL
                        ORDER BY occurred_at
                        LIMIT 1
                        """).query(OffsetDateTime.class).optional().map(OffsetDateTime::toInstant);
    }

    @Override
    public List<PublishedNotification> findPublishedAbout(ApplicationId applicationId) {
        return jdbc.sql("""
                        SELECT kind, published_at
                        FROM outbox_message
                        WHERE grant_application_id = :applicationId AND published_at IS NOT NULL
                        """)
                .param("applicationId", applicationId.value())
                .query((row, number) -> new PublishedNotification(
                        NotificationKind.valueOf(row.getString("kind")),
                        row.getObject("published_at", OffsetDateTime.class).toInstant()))
                .list();
    }

    private static ApplicantNotification notification(ResultSet row) throws SQLException {
        return new ApplicantNotification(
                new NotificationId(row.getObject("id", UUID.class)),
                NotificationKind.valueOf(row.getString("kind")),
                new ApplicationId(row.getObject("grant_application_id", UUID.class)),
                new ApplicationReference(row.getString("application_reference")),
                new UserId(row.getString("applicant_oid")),
                Language.valueOf(row.getString("language")),
                row.getObject("occurred_at", OffsetDateTime.class).toInstant());
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
