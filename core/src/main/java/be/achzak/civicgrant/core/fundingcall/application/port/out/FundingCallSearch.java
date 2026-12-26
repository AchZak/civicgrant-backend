package be.achzak.civicgrant.core.fundingcall.application.port.out;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSearchCriteria;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;

public interface FundingCallSearch {

    // Open calls closing soonest first, then upcoming ones opening soonest first, then closed ones
    // most recently closed first. Ties go by reference, so pages never overlap.
    Page<FundingCallSummary> search(FundingCallSearchCriteria criteria, PageRequest pageRequest);
}
