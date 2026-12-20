package be.achzak.civicgrant.notifier.delivery;

// What the queue should do with the message. A failure worth retrying is an exception instead.
public sealed interface DeliveryOutcome {

    record Delivered() implements DeliveryOutcome {}

    // Retrying can't help: the message goes to the dead-letter queue at once, with this reason.
    record Undeliverable(String reason, String description) implements DeliveryOutcome {}
}
