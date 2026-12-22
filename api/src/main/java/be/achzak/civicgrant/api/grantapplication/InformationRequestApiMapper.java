package be.achzak.civicgrant.api.grantapplication;

import static java.time.ZoneOffset.UTC;

import be.achzak.civicgrant.api.generated.model.InformationRequestDto;
import be.achzak.civicgrant.api.generated.model.RequestInformationRequestDto;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationCommand;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.InformationRequest;
import java.util.UUID;

final class InformationRequestApiMapper {

    private InformationRequestApiMapper() {}

    static RequestInformationCommand toCommand(UUID applicationId, RequestInformationRequestDto request, Actor actor) {
        return new RequestInformationCommand(
                new ApplicationId(applicationId),
                request.getQuestion(),
                request.getReplyBy().toInstant(),
                actor);
    }

    static InformationRequestDto toDto(InformationRequest request) {
        return new InformationRequestDto(
                request.question(),
                request.replyBy().atOffset(UTC),
                request.requestedAt().atOffset(UTC));
    }
}
