package be.achzak.civicgrant.core.grantapplication.application.port.out;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationOrder;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSearchCriteria;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import java.util.List;

// Visibility only: the filters, the order and the paging are SQL, tested in persistence.
public final class InMemoryApplicationSearch implements ApplicationSearch {

    private final List<GrantApplication> applications;

    public InMemoryApplicationSearch(GrantApplication... applications) {
        this.applications = List.of(applications);
    }

    @Override
    public Page<ApplicationSummary> search(
            ApplicationSearchCriteria criteria, ApplicationOrder order, PageRequest pageRequest) {
        List<ApplicationSummary> visible = applications.stream()
                .filter(application -> criteria.visibility().allows(application.applicant(), application.status()))
                .map(InMemoryApplicationSearch::summaryOf)
                .toList();
        return new Page<>(visible, pageRequest.page(), pageRequest.pageSize(), visible.size());
    }

    private static ApplicationSummary summaryOf(GrantApplication application) {
        return new ApplicationSummary(
                application.id(),
                application.reference(),
                application.fundingCallId(),
                application.organisationId(),
                "Buurtwerk vzw",
                application.status(),
                application.proposal().title(),
                application.proposal().requestedAmount(),
                application.submittedAt().orElse(null),
                null,
                application.updatedAt());
    }
}
