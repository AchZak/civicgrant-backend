package be.achzak.civicgrant.core.grantapplication.application.port.in;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;

public interface SearchApplicationsUseCase {

    Page<ApplicationSummary> search(SearchApplicationsQuery query);
}
