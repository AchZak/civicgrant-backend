package be.achzak.civicgrant.core.audit.application.port.out;

import be.achzak.civicgrant.core.audit.domain.AuditEntry;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import java.util.List;

public interface AuditTrail {

    void append(AuditEntry entry);

    List<AuditEntry> findAbout(ApplicationId applicationId);
}
