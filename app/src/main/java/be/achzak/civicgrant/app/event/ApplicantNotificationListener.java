package be.achzak.civicgrant.app.event;

import be.achzak.civicgrant.core.grantapplication.application.port.out.GrantApplicationRepository;
import be.achzak.civicgrant.core.grantapplication.domain.event.GrantApplicationEvent;
import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

// Inside the use case's transaction, not after commit: the outbox row commits or rolls back with the change.
@Component
@RequiredArgsConstructor
class ApplicantNotificationListener {

    private final GrantApplicationRepository applications;
    private final NotificationOutbox outbox;
    private final ApplicationEventPublisher relayTrigger;

    @EventListener
    void on(GrantApplicationEvent event) {
        ApplicantNotification.from(event, applications.getById(event.applicationId()))
                .ifPresent(this::queue);
    }

    private void queue(ApplicantNotification notification) {
        outbox.add(notification);
        relayTrigger.publishEvent(notification);
    }
}
