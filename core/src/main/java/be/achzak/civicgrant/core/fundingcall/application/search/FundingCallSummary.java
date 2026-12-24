package be.achzak.civicgrant.core.fundingcall.application.search;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.fundingcall.domain.BudgetEnvelope;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;

public record FundingCallSummary(
        FundingCallId id,
        FundingCallReference reference,
        LocalizedText title,
        SubmissionPeriod submissionPeriod,
        BudgetEnvelope budget) {}
