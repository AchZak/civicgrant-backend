package be.achzak.civicgrant.core.audit.application.port.in;

import be.achzak.civicgrant.core.audit.domain.AuditAction;
import be.achzak.civicgrant.core.audit.domain.AuditEntry;
import be.achzak.civicgrant.core.notification.application.published.PublishedNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import java.time.Instant;
import java.util.Optional;

public record HistoryEntry(HistoryStep step, Instant occurredAt) {

    // Milestones only, without actor or details: everyone who may see the application gets the same history.
    public static Optional<HistoryEntry> from(AuditEntry entry) {
        return stepOf(entry.action()).map(step -> new HistoryEntry(step, entry.occurredAt()));
    }

    public static HistoryEntry from(PublishedNotification notification) {
        return new HistoryEntry(stepOf(notification.kind()), notification.publishedAt());
    }

    private static Optional<HistoryStep> stepOf(AuditAction action) {
        return switch (action) {
            case APPLICATION_CREATED -> Optional.of(HistoryStep.CREATED);
            case APPLICATION_SUBMITTED -> Optional.of(HistoryStep.SUBMITTED);
            case INFORMATION_REQUESTED -> Optional.of(HistoryStep.INFORMATION_REQUESTED);
            case INFORMATION_PROVIDED -> Optional.of(HistoryStep.INFORMATION_PROVIDED);
            case ASSESSMENT_RECORDED -> Optional.of(HistoryStep.ASSESSED);
            case APPLICATION_APPROVED -> Optional.of(HistoryStep.APPROVED);
            case APPLICATION_REJECTED -> Optional.of(HistoryStep.REJECTED);
            case APPLICATION_EDITED -> Optional.empty();
            case DOCUMENT_ATTACHED -> Optional.empty();
            case DOCUMENT_REMOVED -> Optional.empty();
            case ORGANISATION_REGISTERED -> Optional.empty();
            case FUNDING_CALL_LAUNCHED -> Optional.empty();
            case FUNDING_CALL_CORRECTED -> Optional.empty();
        };
    }

    private static HistoryStep stepOf(NotificationKind kind) {
        return switch (kind) {
            case APPLICATION_RECEIVED -> HistoryStep.RECEIPT_EMAILED;
            case INFORMATION_REQUESTED -> HistoryStep.INFORMATION_REQUEST_EMAILED;
            case DECISION_AVAILABLE -> HistoryStep.DECISION_EMAILED;
        };
    }
}
