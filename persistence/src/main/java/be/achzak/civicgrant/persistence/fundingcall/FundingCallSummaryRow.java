package be.achzak.civicgrant.persistence.fundingcall;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

record FundingCallSummaryRow(
        UUID id,
        String reference,
        String titleNl,
        String titleFr,
        Instant opensAt,
        Instant closesAt,
        BigDecimal totalBudget,
        BigDecimal committedAmount,
        BigDecimal maxAmountPerApplication) {}
