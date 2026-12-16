package be.achzak.civicgrant.persistence.audit;

import be.achzak.civicgrant.core.audit.application.port.out.AuditTrail;
import be.achzak.civicgrant.core.audit.domain.AuditEntry;
import be.achzak.civicgrant.core.audit.domain.AuditSubject;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import jakarta.persistence.EntityManager;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class AuditTrailPersistenceAdapter implements AuditTrail {

    private final EntityManager entityManager;

    @Override
    public void append(AuditEntry entry) {
        entityManager.persist(AuditEventJpaMapper.toEntity(entry));
    }

    @Override
    public List<AuditEntry> findAbout(ApplicationId applicationId) {
        AuditSubject subject = new AuditSubject.Application(applicationId);
        return entityManager
                .createQuery(
                        "SELECT e FROM AuditEventJpaEntity e WHERE e.grantApplicationId = :applicationId",
                        AuditEventJpaEntity.class)
                .setParameter("applicationId", applicationId.value())
                .getResultStream()
                .map(event -> AuditEventJpaMapper.toDomain(subject, event))
                .toList();
    }
}
