package be.achzak.civicgrant.core.audit.application.service;

import be.achzak.civicgrant.core.audit.application.port.in.HistoryEntry;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryQuery;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryUseCase;
import be.achzak.civicgrant.core.audit.application.port.out.AuditTrail;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.grantapplication.application.port.out.GrantApplicationRepository;
import be.achzak.civicgrant.core.notification.application.port.out.NotificationOutbox;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListApplicationHistoryService implements ListApplicationHistoryUseCase {

    private static final Comparator<HistoryEntry> OLDEST_FIRST =
            Comparator.comparing(HistoryEntry::occurredAt).thenComparing(HistoryEntry::step);

    private final GrantApplicationRepository applications;
    private final AuditTrail auditTrail;
    private final NotificationOutbox outbox;

    @Override
    @Transactional(readOnly = true)
    public List<HistoryEntry> list(ListApplicationHistoryQuery query) {
        query.actor().requireAnyRole(Role.APPLICANT, Role.ASSESSOR, Role.DECISION_MAKER);
        applications.getById(query.applicationId()).ensureVisibleTo(query.actor());
        Stream<HistoryEntry> milestones = auditTrail.findAbout(query.applicationId()).stream()
                .flatMap(entry -> HistoryEntry.from(entry).stream());
        Stream<HistoryEntry> emails =
                outbox.findPublishedAbout(query.applicationId()).stream().map(HistoryEntry::from);
        return Stream.concat(milestones, emails).sorted(OLDEST_FIRST).toList();
    }
}
