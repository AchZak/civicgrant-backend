package be.achzak.civicgrant.core.audit.application.port.out;

import be.achzak.civicgrant.core.audit.domain.AuditEntry;
import be.achzak.civicgrant.core.audit.domain.AuditSubject;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import java.util.ArrayList;
import java.util.List;

public final class InMemoryAuditTrail implements AuditTrail {

    private final List<AuditEntry> entries = new ArrayList<>();

    public InMemoryAuditTrail(AuditEntry... entries) {
        this.entries.addAll(List.of(entries));
    }

    @Override
    public void append(AuditEntry entry) {
        entries.add(entry);
    }

    @Override
    public List<AuditEntry> findAbout(ApplicationId applicationId) {
        AuditSubject subject = new AuditSubject.Application(applicationId);
        return entries.stream().filter(entry -> entry.subject().equals(subject)).toList();
    }
}
