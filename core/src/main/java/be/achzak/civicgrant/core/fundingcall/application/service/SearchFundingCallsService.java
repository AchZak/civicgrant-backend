package be.achzak.civicgrant.core.fundingcall.application.service;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.application.port.in.SearchFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.SearchFundingCallsUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallSearch;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSearchCriteria;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SearchFundingCallsService implements SearchFundingCallsUseCase {

    private final FundingCallSearch fundingCalls;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public Page<FundingCallSummary> search(SearchFundingCallsQuery query) {
        query.actor().requireAnyRole(Role.APPLICANT, Role.ASSESSOR, Role.DECISION_MAKER, Role.PROGRAMME_MANAGER);
        FundingCallSearchCriteria criteria = new FundingCallSearchCriteria(query.statuses(), clock.instant());
        return fundingCalls.search(criteria, query.pageRequest());
    }
}
