package be.achzak.civicgrant.api.grantapplication;

import be.achzak.civicgrant.api.generated.api.InformationRequestsApi;
import be.achzak.civicgrant.api.generated.model.InformationRequestDto;
import be.achzak.civicgrant.api.generated.model.RequestInformationRequestDto;
import be.achzak.civicgrant.api.security.CurrentActor;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationQuery;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationUseCase;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import io.github.belgif.rest.problem.ResourceNotFoundProblem;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
class InformationRequestController implements InformationRequestsApi {

    private final RequestInformationUseCase requestInformation;
    private final GetApplicationUseCase getApplication;
    private final CurrentActor currentActor;

    @Override
    public ResponseEntity<InformationRequestDto> requestInformation(
            UUID applicationId, RequestInformationRequestDto requestInformationRequest) {
        Actor actor = currentActor.get();
        requestInformation.request(
                InformationRequestApiMapper.toCommand(applicationId, requestInformationRequest, actor));
        return ResponseEntity.created(ServletUriComponentsBuilder.fromCurrentRequestUri()
                        .build()
                        .toUri())
                .body(read(new ApplicationId(applicationId), actor));
    }

    @Override
    public ResponseEntity<InformationRequestDto> getInformationRequest(UUID applicationId) {
        return ResponseEntity.ok(read(new ApplicationId(applicationId), currentActor.get()));
    }

    private InformationRequestDto read(ApplicationId id, Actor actor) {
        return getApplication
                .get(new GetApplicationQuery(id, actor))
                .informationRequest()
                .map(InformationRequestApiMapper::toDto)
                .orElseThrow(ResourceNotFoundProblem::new);
    }
}
