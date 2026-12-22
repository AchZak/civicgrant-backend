package be.achzak.civicgrant.core.audit.application.port.in;

// In lifecycle order, which also orders steps recorded at the same moment.
public enum HistoryStep {
    CREATED,
    SUBMITTED,
    RECEIPT_EMAILED,
    INFORMATION_REQUESTED,
    INFORMATION_REQUEST_EMAILED,
    INFORMATION_PROVIDED,
    ASSESSED,
    APPROVED,
    REJECTED,
    DECISION_EMAILED
}
