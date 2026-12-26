package be.achzak.civicgrant.persistence.fundingcall;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallSearch;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSearchCriteria;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;
import be.achzak.civicgrant.core.fundingcall.domain.BudgetEnvelope;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import jakarta.persistence.EntityManager;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class FundingCallSearchPersistenceAdapter implements FundingCallSearch {

    private static final String WITH_STATUS = """
            from FundingCallJpaEntity call
            where case when call.opensAt > :moment then 'UPCOMING'
                       when call.closesAt <= :moment then 'CLOSED'
                       else 'OPEN' end in :statuses
            """;

    private static final String COUNT = "select count(call) " + WITH_STATUS;

    // Each status sorts on its own date, which is null and so a tie for the calls in another status.
    private static final String PAGE = """
            select call.id, call.reference, call.titleNl, call.titleFr, call.opensAt, call.closesAt,
                   call.totalBudget, call.committedAmount, call.maxAmountPerApplication
            """ + WITH_STATUS + """
            order by case when call.opensAt > :moment then 2 when call.closesAt <= :moment then 3 else 1 end,
                     case when call.opensAt <= :moment and call.closesAt > :moment then call.closesAt end,
                     case when call.opensAt > :moment then call.opensAt end,
                     case when call.closesAt <= :moment then call.closesAt end desc,
                     call.reference
            """;

    private final EntityManager entityManager;

    @Override
    public Page<FundingCallSummary> search(FundingCallSearchCriteria criteria, PageRequest pageRequest) {
        long total = count(criteria);
        List<FundingCallSummary> items = pageRequest.offset() < total ? load(criteria, pageRequest) : List.of();
        return new Page<>(items, pageRequest.page(), pageRequest.pageSize(), total);
    }

    private long count(FundingCallSearchCriteria criteria) {
        return entityManager
                .createQuery(COUNT, Long.class)
                .setParameter("moment", criteria.moment())
                .setParameter("statuses", namesOf(criteria.statuses()))
                .getSingleResult();
    }

    private List<FundingCallSummary> load(FundingCallSearchCriteria criteria, PageRequest pageRequest) {
        return entityManager
                .createQuery(PAGE, FundingCallSummaryRow.class)
                .setParameter("moment", criteria.moment())
                .setParameter("statuses", namesOf(criteria.statuses()))
                .setFirstResult((int) pageRequest.offset())
                .setMaxResults(pageRequest.pageSize())
                .getResultStream()
                .map(FundingCallSearchPersistenceAdapter::toSummary)
                .toList();
    }

    private static List<String> namesOf(Set<FundingCallStatus> statuses) {
        Set<FundingCallStatus> wanted = statuses.isEmpty() ? EnumSet.allOf(FundingCallStatus.class) : statuses;
        return wanted.stream().map(FundingCallStatus::name).toList();
    }

    private static FundingCallSummary toSummary(FundingCallSummaryRow row) {
        return new FundingCallSummary(
                new FundingCallId(row.id()),
                new FundingCallReference(row.reference()),
                new LocalizedText(row.titleNl(), row.titleFr()),
                new SubmissionPeriod(row.opensAt(), row.closesAt()),
                new BudgetEnvelope(
                        new Money(row.totalBudget()),
                        new Money(row.committedAmount()),
                        new Money(row.maxAmountPerApplication())));
    }
}
