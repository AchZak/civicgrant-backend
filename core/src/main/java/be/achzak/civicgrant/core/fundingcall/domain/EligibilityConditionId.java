package be.achzak.civicgrant.core.fundingcall.domain;

import java.util.Objects;
import java.util.UUID;

public record EligibilityConditionId(UUID value) {

    public EligibilityConditionId {
        Objects.requireNonNull(value, "value");
    }

    public static EligibilityConditionId generate() {
        return new EligibilityConditionId(UUID.randomUUID());
    }
}
