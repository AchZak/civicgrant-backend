package be.achzak.civicgrant.persistence.grantapplication;

import jakarta.persistence.Embeddable;
import java.util.UUID;

@Embeddable
record ConditionCheckEmbeddable(UUID eligibilityConditionId, boolean met) {}
