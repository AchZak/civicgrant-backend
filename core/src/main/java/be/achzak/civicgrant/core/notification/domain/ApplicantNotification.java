package be.achzak.civicgrant.core.notification.domain;

import static be.achzak.civicgrant.core.notification.domain.NotificationKind.APPLICATION_RECEIVED;
import static be.achzak.civicgrant.core.notification.domain.NotificationKind.DECISION_AVAILABLE;
import static be.achzak.civicgrant.core.notification.domain.NotificationKind.INFORMATION_REQUESTED;

import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationReference;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationApproved;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationCreated;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationEdited;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationRejected;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationSubmitted;
import be.achzak.civicgrant.core.grantapplication.domain.event.AssessmentRecorded;
import be.achzak.civicgrant.core.grantapplication.domain.event.DocumentAttached;
import be.achzak.civicgrant.core.grantapplication.domain.event.DocumentRemoved;
import be.achzak.civicgrant.core.grantapplication.domain.event.GrantApplicationEvent;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationProvided;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationRequested;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public record ApplicantNotification(
        NotificationId id,
        NotificationKind kind,
        ApplicationId applicationId,
        ApplicationReference reference,
        UserId applicant,
        Language language,
        Instant occurredAt) {

    public ApplicantNotification {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(applicationId, "applicationId");
        Objects.requireNonNull(reference, "reference");
        Objects.requireNonNull(applicant, "applicant");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(occurredAt, "occurredAt");
    }

    public static Optional<ApplicantNotification> from(GrantApplicationEvent event, GrantApplication application) {
        if (!event.applicationId().equals(application.id())) {
            throw new IllegalArgumentException(
                    "Event about application " + event.applicationId().value() + " paired with application "
                            + application.id().value());
        }
        return kindOf(event)
                .map(kind -> new ApplicantNotification(
                        NotificationId.generate(),
                        kind,
                        application.id(),
                        application.reference(),
                        application.applicant(),
                        application.proposal().language(),
                        event.occurredAt()));
    }

    private static Optional<NotificationKind> kindOf(GrantApplicationEvent event) {
        return switch (event) {
            case ApplicationSubmitted _ -> Optional.of(APPLICATION_RECEIVED);
            case InformationRequested _ -> Optional.of(INFORMATION_REQUESTED);
            // Never the outcome: the applicant reads it signed in, so no decision lands in a shared mailbox.
            case ApplicationApproved _ -> Optional.of(DECISION_AVAILABLE);
            case ApplicationRejected _ -> Optional.of(DECISION_AVAILABLE);
            case ApplicationCreated _ -> Optional.empty();
            case ApplicationEdited _ -> Optional.empty();
            case DocumentAttached _ -> Optional.empty();
            case DocumentRemoved _ -> Optional.empty();
            case InformationProvided _ -> Optional.empty();
            case AssessmentRecorded _ -> Optional.empty();
        };
    }
}
