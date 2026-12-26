package be.achzak.civicgrant.persistence.grantapplication;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.grantapplication.application.port.out.ApplicationSearch;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationOrder;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSearchCriteria;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationReference;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationStatus;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationVisibility;
import be.achzak.civicgrant.core.organisation.domain.OrganisationId;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Nulls;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class ApplicationSearchPersistenceAdapter implements ApplicationSearch {

    private final EntityManager entityManager;

    @Override
    public Page<ApplicationSummary> search(
            ApplicationSearchCriteria criteria, ApplicationOrder order, PageRequest pageRequest) {
        long total = count(criteria);
        List<ApplicationSummary> items = pageRequest.offset() < total ? load(criteria, order, pageRequest) : List.of();
        return new Page<>(items, pageRequest.page(), pageRequest.pageSize(), total);
    }

    private long count(ApplicationSearchCriteria criteria) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<Long> query = builder.createQuery(Long.class);
        Root<GrantApplicationJpaEntity> application = query.from(GrantApplicationJpaEntity.class);
        query.select(builder.count(application)).where(predicates(criteria, builder, application));
        return entityManager.createQuery(query).getSingleResult();
    }

    private List<ApplicationSummary> load(
            ApplicationSearchCriteria criteria, ApplicationOrder order, PageRequest pageRequest) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<GrantApplicationSummaryRow> query = builder.createQuery(GrantApplicationSummaryRow.class);
        Root<GrantApplicationJpaEntity> application = query.from(GrantApplicationJpaEntity.class);
        Join<GrantApplicationJpaEntity, ApplyingOrganisationJpaEntity> organisation =
                application.join(ApplyingOrganisationJpaEntity.class);
        organisation.on(builder.equal(
                organisation.get(ApplyingOrganisationJpaEntity_.id),
                application.get(GrantApplicationJpaEntity_.organisationId)));
        Join<GrantApplicationJpaEntity, InformationRequestJpaEntity> awaitedReply =
                application.join(GrantApplicationJpaEntity_.informationRequest, JoinType.LEFT);
        awaitedReply.on(builder.equal(
                application.get(GrantApplicationJpaEntity_.status), ApplicationStatus.INFORMATION_REQUESTED));
        query.select(builder.construct(
                        GrantApplicationSummaryRow.class,
                        application.get(GrantApplicationJpaEntity_.id),
                        application.get(GrantApplicationJpaEntity_.reference),
                        application.get(GrantApplicationJpaEntity_.fundingCallId),
                        application.get(GrantApplicationJpaEntity_.organisationId),
                        organisation.get(ApplyingOrganisationJpaEntity_.name),
                        application.get(GrantApplicationJpaEntity_.status),
                        application.get(GrantApplicationJpaEntity_.projectTitle),
                        application.get(GrantApplicationJpaEntity_.requestedAmount),
                        application.get(GrantApplicationJpaEntity_.submittedAt),
                        awaitedReply.get(InformationRequestJpaEntity_.replyBy),
                        application.get(GrantApplicationJpaEntity_.updatedAt)))
                .where(predicates(criteria, builder, application))
                .orderBy(
                        switch (order) {
                            case LAST_CHANGED_FIRST ->
                                builder.desc(application.get(GrantApplicationJpaEntity_.updatedAt));
                            case FIRST_SUBMITTED_FIRST ->
                                builder.asc(application.get(GrantApplicationJpaEntity_.submittedAt), Nulls.LAST);
                        },
                        builder.asc(application.get(GrantApplicationJpaEntity_.id)));
        return entityManager
                .createQuery(query)
                .setFirstResult((int) pageRequest.offset())
                .setMaxResults(pageRequest.pageSize())
                .getResultStream()
                .map(ApplicationSearchPersistenceAdapter::toSummary)
                .toList();
    }

    private static Predicate[] predicates(
            ApplicationSearchCriteria criteria, CriteriaBuilder builder, Root<GrantApplicationJpaEntity> application) {
        List<Predicate> predicates = new ArrayList<>();
        ApplicationVisibility visibility = criteria.visibility();
        Predicate own = builder.equal(
                application.get(GrantApplicationJpaEntity_.applicantOid),
                visibility.user().value());
        Predicate leftDraft =
                builder.notEqual(application.get(GrantApplicationJpaEntity_.status), ApplicationStatus.DRAFT);
        predicates.add(visibility.staff() ? builder.or(own, leftDraft) : own);
        if (!criteria.statuses().isEmpty()) {
            predicates.add(application.get(GrantApplicationJpaEntity_.status).in(criteria.statuses()));
        }
        if (!criteria.fundingCalls().isEmpty()) {
            predicates.add(application
                    .get(GrantApplicationJpaEntity_.fundingCallId)
                    .in(criteria.fundingCalls().stream()
                            .map(FundingCallId::value)
                            .toList()));
        }
        return predicates.toArray(Predicate[]::new);
    }

    private static ApplicationSummary toSummary(GrantApplicationSummaryRow row) {
        return new ApplicationSummary(
                new ApplicationId(row.id()),
                new ApplicationReference(row.reference()),
                new FundingCallId(row.fundingCallId()),
                new OrganisationId(row.organisationId()),
                row.organisationName(),
                row.status(),
                row.projectTitle(),
                new Money(row.requestedAmount()),
                row.submittedAt(),
                row.replyBy(),
                row.updatedAt());
    }
}
