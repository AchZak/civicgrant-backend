package be.achzak.civicgrant.app.event;

import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.binder.MeterBinder;
import java.time.Clock;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class OutboxMetrics implements MeterBinder {

    static final String WAITING = "civicgrant.notifications.waiting";

    private final NotificationOutbox outbox;
    private final Clock clock;

    // Read from the outbox itself, not reported by the relay: a relay that hangs has to show too.
    @Override
    public void bindTo(MeterRegistry registry) {
        Gauge.builder(WAITING, this, OutboxMetrics::secondsWaiting)
                .description("How long the oldest notification has been waiting to leave for Service Bus")
                .baseUnit("seconds")
                .register(registry);
    }

    private double secondsWaiting() {
        return outbox.unpublishedSince()
                .map(since -> Duration.between(since, clock.instant()).toSeconds())
                .orElse(0L);
    }
}
