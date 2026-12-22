package be.achzak.civicgrant.api.grantapplication;

import be.achzak.civicgrant.api.generated.api.InformationRequestsApi;
import be.achzak.civicgrant.api.generated.model.InformationReplyDto;
import be.achzak.civicgrant.api.generated.model.InformationReplyRequestDto;
import be.achzak.civicgrant.api.generated.model.InformationRequestDto;
import be.achzak.civicgrant.api.generated.model.RequestInformationRequestDto;
import be.achzak.civicgrant.api.security.CurrentActor;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationQuery;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.ReplyToInformationRequestUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationUseCase;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.InformationRequest;
import io.github.belgif.rest.problem.ResourceNotFoundProblem;
import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
class InformationRequestController implements InformationRequestsApi {

    private final RequestInformationUseCase requestInformation;
    private final ReplyToInformationRequestUseCase replyToInformationRequest;
    private final GetApplicationUseCase getApplication;
    private final CurrentActor currentActor;

    @Override
    public ResponseEntity<InformationRequestDto> requestInformation(
            UUID applicationId, RequestInformationRequestDto requestInformationRequest) {
        Actor actor = currentActor.get();
        requestInformation.request(
                InformationRequestApiMapper.toCommand(applicationId, requestInformationRequest, actor));
        return ResponseEntity.created(requestUri()).body(readRequest(applicationId, actor));
    }

    @Override
    public ResponseEntity<InformationRequestDto> getInformationRequest(UUID applicationId) {
        return ResponseEntity.ok(readRequest(applicationId, currentActor.get()));
    }

    @Override
    public ResponseEntity<InformationReplyDto> replyToInformationRequest(
            UUID applicationId, InformationReplyRequestDto informationReplyRequest) {
        Actor actor = currentActor.get();
        replyToInformationRequest.reply(
                InformationRequestApiMapper.toCommand(applicationId, informationReplyRequest, actor));
        return ResponseEntity.created(requestUri()).body(readReply(applicationId, actor));
    }

    @Override
    public ResponseEntity<InformationReplyDto> getInformationReply(UUID applicationId) {
        return ResponseEntity.ok(readReply(applicationId, currentActor.get()));
    }

    private InformationRequestDto readRequest(UUID applicationId, Actor actor) {
        return informationRequest(applicationId, actor)
                .map(InformationRequestApiMapper::toDto)
                .orElseThrow(ResourceNotFoundProblem::new);
    }

    private InformationReplyDto readReply(UUID applicationId, Actor actor) {
        return informationRequest(applicationId, actor)
                .map(InformationRequest::reply)
                .map(InformationRequestApiMapper::toDto)
                .orElseThrow(ResourceNotFoundProblem::new);
    }

    private Optional<InformationRequest> informationRequest(UUID applicationId, Actor actor) {
        return getApplication
                .get(new GetApplicationQuery(new ApplicationId(applicationId), actor))
                .informationRequest();
    }

    private static URI requestUri() {
        return ServletUriComponentsBuilder.fromCurrentRequestUri().build().toUri();
    }
}
