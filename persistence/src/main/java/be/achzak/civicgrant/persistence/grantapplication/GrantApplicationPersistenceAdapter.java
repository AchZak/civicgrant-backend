package be.achzak.civicgrant.persistence.grantapplication;

import static be.achzak.civicgrant.core.common.domain.error.CommonErrorCode.CONCURRENT_UPDATE;

import be.achzak.civicgrant.core.common.domain.error.ConflictException;
import be.achzak.civicgrant.core.grantapplication.application.port.out.GrantApplicationRepository;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import jakarta.persistence.EntityManager;
import jakarta.persistence.OptimisticLockException;
import java.util.List;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class GrantApplicationPersistenceAdapter implements GrantApplicationRepository {

    // Hibernate inserts these rows before it checks the application's version, so a lost race breaks their key first.
    private static final List<String> ONE_PER_APPLICATION =
            List.of("information_request_pkey", "assessment_pkey", "decision_pkey");

    private final EntityManager entityManager;

    @Override
    public Optional<GrantApplication> findById(ApplicationId id) {
        return Optional.ofNullable(entityManager.find(GrantApplicationJpaEntity.class, id.value()))
                .map(GrantApplicationJpaMapper::toDomain);
    }

    @Override
    public void save(GrantApplication application) {
        GrantApplicationJpaEntity stored = entityManager.find(
                GrantApplicationJpaEntity.class, application.id().value());
        if (stored == null) {
            entityManager.persist(GrantApplicationJpaMapper.toEntity(application));
        } else if (stored.getVersion() == application.version()) {
            GrantApplicationJpaMapper.update(stored, application);
        } else {
            throw concurrentUpdate(application);
        }
        try {
            // Flushed now, so an update that lost a race fails here, where it can become a conflict.
            entityManager.flush();
        } catch (OptimisticLockException e) {
            throw concurrentUpdate(application);
        } catch (ConstraintViolationException e) {
            if (ONE_PER_APPLICATION.stream().noneMatch(key -> key.equals(e.getConstraintName()))) {
                throw e;
            }
            throw concurrentUpdate(application);
        }
    }

    private static ConflictException concurrentUpdate(GrantApplication application) {
        return new ConflictException(
                CONCURRENT_UPDATE,
                "Application " + application.reference().value() + " was changed by someone else since it was read");
    }
}
