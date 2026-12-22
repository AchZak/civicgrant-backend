package be.achzak.civicgrant.core.audit.application.service;

import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApprovedApplication;
import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.core.audit.application.port.in.HistoryEntry;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryStep;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryQuery;
import be.achzak.civicgrant.core.audit.application.port.out.InMemoryAuditTrail;
import be.achzak.civicgrant.core.audit.domain.AuditAction;
import be.achzak.civicgrant.core.audit.domain.AuditEntry;
import be.achzak.civicgrant.core.audit.domain.AuditSubject;
import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.grantapplication.application.port.out.InMemoryGrantApplicationRepository;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import be.achzak.civicgrant.core.notification.application.port.out.InMemoryNotificationOutbox;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import be.achzak.civicgrant.core.notification.domain.NotificationId;
import be.achzak.civicgrant.core.notification.domain.NotificationKind;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Listing an application's history")
class ListApplicationHistoryServiceTest {

    private static final Instant MONDAY = Instant.parse("2026-04-13T09:00:00Z");

    private final GrantApplication application = anApprovedApplication().build();
    private final InMemoryNotificationOutbox outbox = new InMemoryNotificationOutbox();

    @Test
    @DisplayName("lists the milestones oldest first, leaving out edits and documents")
    void listsTheMilestonesOldestFirst() {
        // given
        ListApplicationHistoryService service = serviceWith(new InMemoryAuditTrail(
                entry(AuditAction.APPLICATION_APPROVED, 5),
                entry(AuditAction.APPLICATION_CREATED, 0),
                entry(AuditAction.APPLICATION_EDITED, 1),
                entry(AuditAction.DOCUMENT_ATTACHED, 1),
                entry(AuditAction.DOCUMENT_REMOVED, 1),
                entry(AuditAction.APPLICATION_SUBMITTED, 2),
                entry(AuditAction.INFORMATION_REQUESTED, 3),
                entry(AuditAction.INFORMATION_PROVIDED, 4),
                entry(AuditAction.ASSESSMENT_RECORDED, 4)));

        // when
        List<HistoryEntry> history = service.list(new ListApplicationHistoryQuery(application.id(), anApplicant()));

        // then
        assertThat(history)
                .containsExactly(
                        new HistoryEntry(HistoryStep.CREATED, day(0)),
                        new HistoryEntry(HistoryStep.SUBMITTED, day(2)),
                        new HistoryEntry(HistoryStep.INFORMATION_REQUESTED, day(3)),
                        new HistoryEntry(HistoryStep.INFORMATION_PROVIDED, day(4)),
                        new HistoryEntry(HistoryStep.ASSESSED, day(4)),
                        new HistoryEntry(HistoryStep.APPROVED, day(5)));
    }

    @Test
    @DisplayName("shows a rejection as its own step")
    void showsARejectionAsItsOwnStep() {
        // given
        ListApplicationHistoryService service =
                serviceWith(new InMemoryAuditTrail(entry(AuditAction.APPLICATION_REJECTED, 5)));

        // when
        List<HistoryEntry> history = service.list(new ListApplicationHistoryQuery(application.id(), anAssessor()));

        // then
        assertThat(history).containsExactly(new HistoryEntry(HistoryStep.REJECTED, day(5)));
    }

    @Test
    @DisplayName("puts each e-mail at the moment it was published, among the milestones")
    void putsEachEmailAtTheMomentItWasPublished() {
        // given
        ListApplicationHistoryService service = serviceWith(new InMemoryAuditTrail(
                entry(AuditAction.APPLICATION_SUBMITTED, 2),
                entry(AuditAction.INFORMATION_REQUESTED, 3),
                entry(AuditAction.ASSESSMENT_RECORDED, 4),
                entry(AuditAction.APPLICATION_APPROVED, 5)));
        publish(NotificationKind.DECISION_AVAILABLE, day(5).plus(Duration.ofSeconds(3)));
        publish(NotificationKind.APPLICATION_RECEIVED, day(2).plus(Duration.ofSeconds(3)));
        publish(NotificationKind.INFORMATION_REQUESTED, day(3).plus(Duration.ofSeconds(3)));
        publishNotificationAbout(ApplicationId.generate());
        outbox.add(notification(application.id(), NotificationKind.DECISION_AVAILABLE));

        // when
        List<HistoryEntry> history = service.list(new ListApplicationHistoryQuery(application.id(), anApplicant()));

        // then
        assertThat(history)
                .extracting(HistoryEntry::step)
                .containsExactly(
                        HistoryStep.SUBMITTED,
                        HistoryStep.RECEIPT_EMAILED,
                        HistoryStep.INFORMATION_REQUESTED,
                        HistoryStep.INFORMATION_REQUEST_EMAILED,
                        HistoryStep.ASSESSED,
                        HistoryStep.APPROVED,
                        HistoryStep.DECISION_EMAILED);
    }

    @Test
    @DisplayName("orders steps recorded at the same moment by the lifecycle")
    void ordersStepsAtTheSameMomentByTheLifecycle() {
        // given
        ListApplicationHistoryService service = serviceWith(new InMemoryAuditTrail(
                entry(AuditAction.APPLICATION_SUBMITTED, 2), entry(AuditAction.APPLICATION_CREATED, 2)));
        publish(NotificationKind.APPLICATION_RECEIVED, day(2));

        // when
        List<HistoryEntry> history = service.list(new ListApplicationHistoryQuery(application.id(), anApplicant()));

        // then
        assertThat(history)
                .extracting(HistoryEntry::step)
                .containsExactly(HistoryStep.CREATED, HistoryStep.SUBMITTED, HistoryStep.RECEIPT_EMAILED);
    }

    private ListApplicationHistoryService serviceWith(InMemoryAuditTrail auditTrail) {
        return new ListApplicationHistoryService(
                new InMemoryGrantApplicationRepository(application), auditTrail, outbox);
    }

    private AuditEntry entry(AuditAction action, int daysAfterMonday) {
        return new AuditEntry(
                new AuditSubject.Application(application.id()),
                action,
                new UserId("someone-1"),
                day(daysAfterMonday),
                Map.of());
    }

    private void publish(NotificationKind kind, Instant publishedAt) {
        ApplicantNotification notification = notification(application.id(), kind);
        outbox.add(notification);
        outbox.markPublished(notification.id(), publishedAt);
    }

    private void publishNotificationAbout(ApplicationId other) {
        ApplicantNotification notification = notification(other, NotificationKind.APPLICATION_RECEIVED);
        outbox.add(notification);
        outbox.markPublished(notification.id(), day(3));
    }

    private ApplicantNotification notification(ApplicationId about, NotificationKind kind) {
        return new ApplicantNotification(
                NotificationId.generate(),
                kind,
                about,
                application.reference(),
                application.applicant(),
                application.proposal().language(),
                MONDAY);
    }

    private static Instant day(int daysAfterMonday) {
        return MONDAY.plus(Duration.ofDays(daysAfterMonday));
    }
}
