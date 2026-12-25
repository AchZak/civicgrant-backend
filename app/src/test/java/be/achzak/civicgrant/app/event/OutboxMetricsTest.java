package be.achzak.civicgrant.app.event;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.mock;

import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Outbox metrics")
class OutboxMetricsTest {

    private static final Instant NOW = Instant.parse("2026-12-24T18:00:00Z");

    private final NotificationOutbox outbox = mock(NotificationOutbox.class);
    private final SimpleMeterRegistry registry = new SimpleMeterRegistry();

    // Kept in a field: a gauge doesn't keep its object alive, and reads NaN once that's collected.
    private final OutboxMetrics metrics = new OutboxMetrics(outbox, Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void bindTheMetrics() {
        metrics.bindTo(registry);
    }

    @Test
    @DisplayName("shows how many seconds the oldest notification has been waiting")
    void showsHowManySecondsTheOldestNotificationHasBeenWaiting() {
        // given
        given(outbox.unpublishedSince()).willReturn(Optional.of(NOW.minus(Duration.ofMinutes(5))));

        // when
        double waiting = registry.get(OutboxMetrics.WAITING).gauge().value();

        // then
        assertThat(waiting).isEqualTo(300);
    }

    @Test
    @DisplayName("shows zero when nothing is waiting")
    void showsZeroWhenNothingIsWaiting() {
        // given
        given(outbox.unpublishedSince()).willReturn(Optional.empty());

        // when
        double waiting = registry.get(OutboxMetrics.WAITING).gauge().value();

        // then
        assertThat(waiting).isZero();
    }
}
