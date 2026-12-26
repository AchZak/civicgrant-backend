package be.achzak.civicgrant.core.grantapplication.domain;

import be.achzak.civicgrant.core.fundingcall.domain.EligibilityConditionId;
import java.util.Objects;

public record ConditionCheck(EligibilityConditionId conditionId, boolean met) {

    public ConditionCheck {
        Objects.requireNonNull(conditionId, "conditionId");
    }
}
