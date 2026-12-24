package be.achzak.civicgrant.core.grantapplication.application.service;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.grantapplication.application.port.in.SearchApplicationsQuery;
import be.achzak.civicgrant.core.grantapplication.application.port.in.SearchApplicationsUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.out.ApplicationSearch;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSearchCriteria;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationVisibility;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SearchApplicationsService implements SearchApplicationsUseCase {

    private final ApplicationSearch applications;

    @Override
    @Transactional(readOnly = true)
    public Page<ApplicationSummary> search(SearchApplicationsQuery query) {
        query.actor().requireAnyRole(Role.APPLICANT, Role.ASSESSOR, Role.DECISION_MAKER);
        ApplicationSearchCriteria criteria = new ApplicationSearchCriteria(
                ApplicationVisibility.of(query.actor()), query.statuses(), query.fundingCalls());
        return applications.search(criteria, query.order(), query.pageRequest());
    }
}
