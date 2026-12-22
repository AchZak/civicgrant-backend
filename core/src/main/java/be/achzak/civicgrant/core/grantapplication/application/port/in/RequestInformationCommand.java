package be.achzak.civicgrant.core.grantapplication.application.port.in;

import be.achzak.civicgrant.core.common.application.cqs.Command;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import java.time.Instant;

public record RequestInformationCommand(ApplicationId applicationId, String question, Instant replyBy, Actor actor)
        implements Command {}
