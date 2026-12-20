package be.achzak.civicgrant.core.audit.application.port.in;

import be.achzak.civicgrant.core.common.application.cqs.Query;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;

public record ListApplicationHistoryQuery(ApplicationId applicationId, Actor actor) implements Query {}
