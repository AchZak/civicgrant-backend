package be.achzak.civicgrant.core.fundingcall.application.port.in;

import be.achzak.civicgrant.core.common.application.cqs.Query;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import java.util.Set;

public record SearchFundingCallsQuery(Set<FundingCallStatus> statuses, PageRequest pageRequest, Actor actor)
        implements Query {

    public SearchFundingCallsQuery {
        statuses = Set.copyOf(statuses);
    }
}
