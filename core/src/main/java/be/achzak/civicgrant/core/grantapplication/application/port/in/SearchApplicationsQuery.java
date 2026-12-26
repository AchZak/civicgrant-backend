package be.achzak.civicgrant.core.grantapplication.application.port.in;

import be.achzak.civicgrant.core.common.application.cqs.Query;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationOrder;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationStatus;
import java.util.Set;

public record SearchApplicationsQuery(
        Set<ApplicationStatus> statuses,
        Set<FundingCallId> fundingCalls,
        ApplicationOrder order,
        PageRequest pageRequest,
        Actor actor)
        implements Query {

    public SearchApplicationsQuery {
        statuses = Set.copyOf(statuses);
        fundingCalls = Set.copyOf(fundingCalls);
    }
}
