package be.achzak.civicgrant.core.grantapplication.application.port.in;

import be.achzak.civicgrant.core.common.application.cqs.Command;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ConditionCheck;
import be.achzak.civicgrant.core.grantapplication.domain.Recommendation;
import java.util.Set;

public record RecordAssessmentCommand(
        ApplicationId applicationId,
        Set<ConditionCheck> conditionChecks,
        Recommendation recommendation,
        String comment,
        Actor actor)
        implements Command {}
