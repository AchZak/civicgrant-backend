package be.achzak.civicgrant.core.fundingcall.domain;

import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.ELIGIBILITY_CONDITION_TOO_LONG;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import java.util.Objects;

public record EligibilityCondition(EligibilityConditionId id, LocalizedText text) {

    public static final int MAX_LENGTH = 500;

    public EligibilityCondition {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(text, "text");
        text = BoundedText.strip(text, MAX_LENGTH, ELIGIBILITY_CONDITION_TOO_LONG);
    }
}
