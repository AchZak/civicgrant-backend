package be.achzak.civicgrant.core.grantapplication.application.port.out;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationOrder;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSearchCriteria;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;

public interface ApplicationSearch {

    // Ties go by id, so pages never overlap. Drafts come last when the first submitted comes first.
    Page<ApplicationSummary> search(
            ApplicationSearchCriteria criteria, ApplicationOrder order, PageRequest pageRequest);
}
