package be.achzak.civicgrant.persistence.notification;

import static java.util.concurrent.TimeUnit.SECONDS;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationReference;
import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import be.achzak.civicgrant.core.notification.application.published.PublishedNotification;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import be.achzak.civicgrant.persistence.PersistenceTest;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.IllegalTransactionStateException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@PersistenceTest
@DisplayName("Notification outbox persistence")
class NotificationOutboxAdapterTest {

    private static final Instant NOW = Instant.parse("2026-05-18T09:30:00Z");

    @Autowired
    private NotificationOutbox outbox;

    @Autowired
    private JdbcClient jdbc;

    @Nested
    @DisplayName("Claiming unpublished notifications")
    class Claiming {

        @Test
        @DisplayName("gives back a stored notification with every field")
        void givesBackAStoredNotificationWithEveryField() {
            // given
            ApplicantNotification notification = new ApplicantNotification(
                    NotificationId.generate(),
                    NotificationKind.DECISION_AVAILABLE,
                    ApplicationId.generate(),
                    new ApplicationReference("CG-2026-000042"),
                    new UserId("applicant-2"),
                    Language.FR,
                    NOW);
            outbox.add(notification);

            // when
            List<ApplicantNotification> claimed = outbox.claimUnpublished(10);

            // then
            assertThat(claimed).containsExactly(notification);
        }

        @Test
        @DisplayName("takes the oldest first, up to the limit")
        void takesTheOldestFirstUpToTheLimit() {
            // given
            ApplicantNotification newest = aNotificationAt(NOW.plus(Duration.ofMinutes(2)));
            ApplicantNotification oldest = aNotificationAt(NOW);
            ApplicantNotification middle = aNotificationAt(NOW.plus(Duration.ofMinutes(1)));
            outbox.add(newest);
            outbox.add(oldest);
            outbox.add(middle);

            // when
            List<ApplicantNotification> claimed = outbox.claimUnpublished(2);

            // then
            assertThat(claimed).containsExactly(oldest, middle);
        }
    }

    @Nested
    @DisplayName("Marking a notification published")
    class MarkingPublished {

        @Test
        @DisplayName("stores the moment and never claims it again")
        void storesTheMomentAndNeverClaimsItAgain() {
            // given
            ApplicantNotification notification = aNotificationAt(NOW);
            outbox.add(notification);
            Instant publishedAt = NOW.plus(Duration.ofSeconds(3));

            // when
            outbox.markPublished(notification.id(), publishedAt);

            // then
            assertThat(outbox.claimUnpublished(10)).isEmpty();
            assertThat(jdbc.sql("SELECT published_at FROM civicgrant.outbox_message WHERE id = :id")
                            .param("id", notification.id().value())
                            .query(OffsetDateTime.class)
                            .single()
                            .toInstant())
                    .isEqualTo(publishedAt);
        }

        @Test
        @DisplayName("refuses a notification that was already published")
        void refusesANotificationThatWasAlreadyPublished() {
            // given
            ApplicantNotification notification = aNotificationAt(NOW);
            outbox.add(notification);
            outbox.markPublished(notification.id(), NOW);

            // when
            Throwable thrown = catchThrowable(() -> outbox.markPublished(notification.id(), NOW));

            // then
            assertThat(thrown).isInstanceOf(IllegalStateException.class);
        }
    }

    @Nested
    @DisplayName("Telling since when something is waiting")
    class WaitingSince {

        @Test
        @DisplayName("gives the moment of the oldest unpublished notification, not of an older published one")
        void givesTheMomentOfTheOldestUnpublishedNotification() {
            // given
            ApplicantNotification published = aNotificationAt(NOW.minus(Duration.ofHours(1)));
            outbox.add(published);
            outbox.markPublished(published.id(), NOW);
            outbox.add(aNotificationAt(NOW.plus(Duration.ofMinutes(1))));
            outbox.add(aNotificationAt(NOW));

            // when
            Optional<Instant> since = outbox.unpublishedSince();

            // then
            assertThat(since).contains(NOW);
        }

        @Test
        @DisplayName("gives nothing once everything is published")
        void givesNothingOnceEverythingIsPublished() {
            // given
            ApplicantNotification published = aNotificationAt(NOW);
            outbox.add(published);
            outbox.markPublished(published.id(), NOW);

            // when
            Optional<Instant> since = outbox.unpublishedSince();

            // then
            assertThat(since).isEmpty();
        }
    }

    @Nested
    @DisplayName("Finding what was published about an application")
    class FindingPublished {

        @Test
        @DisplayName("gives back the kind and moment of the application's published notifications only")
        void givesBackTheApplicationsPublishedNotificationsOnly() {
            // given
            ApplicationId application = ApplicationId.generate();
            ApplicantNotification received = aNotificationAbout(application, NotificationKind.APPLICATION_RECEIVED);
            ApplicantNotification decision = aNotificationAbout(application, NotificationKind.DECISION_AVAILABLE);
            ApplicantNotification someoneElses = aNotificationAt(NOW);
            outbox.add(received);
            outbox.add(decision);
            outbox.add(someoneElses);
            Instant publishedAt = NOW.plus(Duration.ofSeconds(3));
            outbox.markPublished(received.id(), publishedAt);
            outbox.markPublished(someoneElses.id(), publishedAt);

            // when
            List<PublishedNotification> found = outbox.findPublishedAbout(application);

            // then
            assertThat(found)
                    .containsExactly(new PublishedNotification(NotificationKind.APPLICATION_RECEIVED, publishedAt));
        }
    }

    @Nested
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    @DisplayName("Holding what a relay claimed")
    class HoldingClaims {

        @Autowired
        private PlatformTransactionManager transactionManager;

        @AfterEach
        void removeCommittedRows() {
            jdbc.sql("DELETE FROM civicgrant.outbox_message").update();
        }

        @Test
        @DisplayName("lets a second relay claim only what the first one doesn't hold, without waiting")
        void letsASecondRelayClaimOnlyWhatTheFirstDoesNotHold() {
            // given
            TransactionTemplate transaction = new TransactionTemplate(transactionManager);
            ApplicantNotification older = aNotificationAt(NOW);
            ApplicantNotification newer = aNotificationAt(NOW.plus(Duration.ofMinutes(1)));
            transaction.executeWithoutResult(status -> {
                outbox.add(older);
                outbox.add(newer);
            });

            // when
            List<ApplicantNotification> claimedBySecond = transaction.execute(status -> {
                outbox.claimUnpublished(1);
                return CompletableFuture.supplyAsync(() -> transaction.execute(other -> outbox.claimUnpublished(10)))
                        .orTimeout(5, SECONDS)
                        .join();
            });

            // then
            assertThat(claimedBySecond).containsExactly(newer);
        }

        @Test
        @DisplayName("refuses to claim outside a transaction, where the lock would end with the statement")
        void refusesToClaimOutsideATransaction() {
            // when
            Throwable thrown = catchThrowable(() -> outbox.claimUnpublished(10));

            // then
            assertThat(thrown).isInstanceOf(IllegalTransactionStateException.class);
        }
    }

    private static ApplicantNotification aNotificationAbout(ApplicationId application, NotificationKind kind) {
        return new ApplicantNotification(
                NotificationId.generate(),
                kind,
                application,
                new ApplicationReference("CG-2026-000042"),
                new UserId("applicant-1"),
                Language.NL,
                NOW);
    }

    private static ApplicantNotification aNotificationAt(Instant occurredAt) {
        return new ApplicantNotification(
                NotificationId.generate(),
                NotificationKind.APPLICATION_RECEIVED,
                ApplicationId.generate(),
                new ApplicationReference("CG-2026-000042"),
                new UserId("applicant-1"),
                Language.NL,
                occurredAt);
    }
}
