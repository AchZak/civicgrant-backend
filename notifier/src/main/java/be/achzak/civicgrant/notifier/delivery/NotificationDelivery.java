package be.achzak.civicgrant.notifier.delivery;

import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome.Delivered;
import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome.Undeliverable;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
public class NotificationDelivery {

    private final JsonMapper json;
    private final RecipientDirectory recipients;
    private final EmailSender emails;
    private final EmailTemplates templates;

    public DeliveryOutcome deliver(@Nullable String messageId, byte[] body) {
        Optional<UUID> notificationId = notificationIdFrom(messageId);
        Optional<NotificationMessage> notification = notificationFrom(body);
        if (notificationId.isEmpty() || notification.isEmpty()) {
            return new Undeliverable("MalformedMessage", "Not an applicant notification as asyncapi.yaml describes it");
        }
        return deliver(notificationId.get(), notification.get());
    }

    private DeliveryOutcome deliver(UUID notificationId, NotificationMessage notification) {
        Optional<String> address = recipients.addressOf(notification.applicantOid());
        if (address.isEmpty()) {
            return new Undeliverable(
                    "NoEmailAddress", "User " + notification.applicantOid() + " has no mail in Microsoft Graph");
        }
        try {
            emails.send(templates.emailFor(notification, address.get()), notificationId);
        } catch (EmailRejectedException rejected) {
            return new Undeliverable(
                    "EmailRejected", Objects.requireNonNull(rejected.getMessage(), "a rejection always says why"));
        }
        return new Delivered();
    }

    private static Optional<UUID> notificationIdFrom(@Nullable String messageId) {
        try {
            return Optional.ofNullable(messageId).map(UUID::fromString);
        } catch (IllegalArgumentException notAUuid) {
            return Optional.empty();
        }
    }

    private Optional<NotificationMessage> notificationFrom(byte[] body) {
        try {
            return Optional.of(json.readValue(body, NotificationMessage.class));
        } catch (JacksonException malformed) {
            return Optional.empty();
        }
    }
}
