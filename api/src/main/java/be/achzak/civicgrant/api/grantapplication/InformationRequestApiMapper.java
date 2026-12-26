package be.achzak.civicgrant.api.grantapplication;

import static java.time.ZoneOffset.UTC;

import be.achzak.civicgrant.api.generated.model.InformationReplyDto;
import be.achzak.civicgrant.api.generated.model.InformationReplyRequestDto;
import be.achzak.civicgrant.api.generated.model.InformationRequestDto;
import be.achzak.civicgrant.api.generated.model.RequestInformationRequestDto;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ReplyToInformationRequestCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationCommand;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.InformationReply;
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

    static ReplyToInformationRequestCommand toCommand(
            UUID applicationId, InformationReplyRequestDto request, Actor actor) {
        return new ReplyToInformationRequestCommand(new ApplicationId(applicationId), request.getAnswer(), actor);
    }

    static InformationRequestDto toDto(InformationRequest request) {
        InformationRequestDto dto = new InformationRequestDto(
                request.question(),
                request.replyBy().atOffset(UTC),
                request.requestedAt().atOffset(UTC));
        InformationReply reply = request.reply();
        if (reply != null) {
            dto.setReply(toDto(reply));
        }
        return dto;
    }

    static InformationReplyDto toDto(InformationReply reply) {
        return new InformationReplyDto(reply.answer(), reply.repliedAt().atOffset(UTC));
    }
}
