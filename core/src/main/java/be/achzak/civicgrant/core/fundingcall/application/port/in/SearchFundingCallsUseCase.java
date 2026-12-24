package be.achzak.civicgrant.core.fundingcall.application.port.in;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;

public interface SearchFundingCallsUseCase {

    Page<FundingCallSummary> search(SearchFundingCallsQuery query);
}
