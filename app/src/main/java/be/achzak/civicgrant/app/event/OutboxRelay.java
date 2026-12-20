package be.achzak.civicgrant.app.event;

import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import be.achzak.civicgrant.core.notification.application.port.out.NotificationPublisher;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

@Component
class OutboxRelay {

    private static final int MAX_PER_RUN = 100;

    private final NotificationOutbox outbox;
    private final NotificationPublisher publisher;
    private final Clock clock;
    private final TransactionTemplate transaction;

    OutboxRelay(
            NotificationOutbox outbox,
            NotificationPublisher publisher,
            Clock clock,
            PlatformTransactionManager transactionManager) {
        this.outbox = outbox;
        this.publisher = publisher;
        this.clock = clock;
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    // Off the request thread: a slow or unreachable Service Bus never holds up the person who acted.
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    void afterCommit(ApplicantNotification queued) {
        relayPending();
    }

    // Sends what an after-commit relay couldn't, and what was queued while no replica ran.
    @Scheduled(fixedDelay = 1, timeUnit = TimeUnit.MINUTES)
    void sweep() {
        relayPending();
    }

    // Bounded, so a row that somehow stays unpublished can't be sent in a loop: the next sweep goes on.
    private void relayPending() {
        int relayed = 0;
        while (relayed < MAX_PER_RUN && Boolean.TRUE.equals(transaction.execute(status -> relayNext()))) {
            relayed++;
        }
    }

    // One row per transaction: a failed send undoes only its own row, and the lock is held for one send.
    private boolean relayNext() {
        List<ApplicantNotification> next = outbox.claimUnpublished(1);
        for (ApplicantNotification notification : next) {
            publisher.publish(notification);
            outbox.markPublished(notification.id(), clock.instant());
        }
        return !next.isEmpty();
    }
}
