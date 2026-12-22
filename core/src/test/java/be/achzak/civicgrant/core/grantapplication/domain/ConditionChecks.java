package be.achzak.civicgrant.core.grantapplication.domain;

import be.achzak.civicgrant.core.fundingcall.domain.EligibilityCondition;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

final class ConditionChecks {

    private ConditionChecks() {}

    static Set<ConditionCheck> allMet(List<EligibilityCondition> conditions) {
        return checks(conditions, true);
    }

    static Set<ConditionCheck> noneMet(List<EligibilityCondition> conditions) {
        return checks(conditions, false);
    }

    private static Set<ConditionCheck> checks(List<EligibilityCondition> conditions, boolean met) {
        return conditions.stream()
                .map(condition -> new ConditionCheck(condition.id(), met))
                .collect(Collectors.toSet());
    }
}
