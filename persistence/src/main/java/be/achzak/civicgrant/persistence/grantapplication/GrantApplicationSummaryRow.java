package be.achzak.civicgrant.persistence.grantapplication;

import be.achzak.civicgrant.core.grantapplication.domain.ApplicationStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

record GrantApplicationSummaryRow(
        UUID id,
        String reference,
        UUID fundingCallId,
        UUID organisationId,
        String organisationName,
        ApplicationStatus status,
        String projectTitle,
        BigDecimal requestedAmount,
        @Nullable Instant submittedAt,
        @Nullable Instant replyBy,
        Instant updatedAt) {}
