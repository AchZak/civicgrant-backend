package be.achzak.civicgrant.core.fundingcall.application.search;

import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import java.time.Instant;
import java.util.Set;

// An empty set doesn't filter: no statuses means every status.
public record FundingCallSearchCriteria(Set<FundingCallStatus> statuses, Instant moment) {

    public FundingCallSearchCriteria {
        statuses = Set.copyOf(statuses);
    }
}
