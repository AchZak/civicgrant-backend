package be.achzak.civicgrant.notifier.delivery;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

// The message body, as api/src/main/openapi/asyncapi.yaml describes it.
record NotificationMessage(
        Kind kind,
        UUID applicationId,
        String applicationReference,
        String applicantOid,
        Language language,
        Instant occurredAt) {

    // Jackson leaves a missing field null: the message is then malformed, not a bug here.
    NotificationMessage {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(applicationId, "applicationId");
        Objects.requireNonNull(applicationReference, "applicationReference");
        Objects.requireNonNull(applicantOid, "applicantOid");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }

    enum Kind {
        APPLICATION_RECEIVED,
        INFORMATION_REQUESTED,
        DECISION_AVAILABLE
    }

    enum Language {
        NL,
        FR
    }
}
