package be.achzak.civicgrant.api.grantapplication;

import be.achzak.civicgrant.api.generated.api.ApplicationsApi;
import be.achzak.civicgrant.api.generated.model.ApplicationDto;
import be.achzak.civicgrant.api.generated.model.ApplicationPageDto;
import be.achzak.civicgrant.api.generated.model.ApplicationSortDto;
import be.achzak.civicgrant.api.generated.model.ApplicationStatusDto;
import be.achzak.civicgrant.api.generated.model.CreateApplicationRequestDto;
import be.achzak.civicgrant.api.generated.model.ProjectProposalDto;
import be.achzak.civicgrant.api.paging.PageLinks;
import be.achzak.civicgrant.api.security.CurrentActor;
import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.domain.error.NotFoundException;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode;
import be.achzak.civicgrant.core.grantapplication.application.port.in.CreateApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.EditApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationQuery;
import be.achzak.civicgrant.core.grantapplication.application.port.in.GetApplicationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.in.SearchApplicationsQuery;
import be.achzak.civicgrant.core.grantapplication.application.port.in.SearchApplicationsUseCase;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.organisation.domain.OrganisationErrorCode;
import io.github.belgif.rest.problem.BadRequestProblem;
import io.github.belgif.rest.problem.api.InEnum;
import io.github.belgif.rest.problem.api.InputValidationIssues;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequiredArgsConstructor
class GrantApplicationController implements ApplicationsApi {

    private final CreateApplicationUseCase createApplication;
    private final EditApplicationUseCase editApplication;
    private final GetApplicationUseCase getApplication;
    private final SearchApplicationsUseCase searchApplications;
    private final CurrentActor currentActor;

    @Override
    public ResponseEntity<ApplicationDto> createApplication(CreateApplicationRequestDto request) {
        Actor actor = currentActor.get();
        ApplicationId id = create(request, actor);
        return ResponseEntity.created(locationOf(id)).body(read(id, actor));
    }

    @Override
    public ResponseEntity<ApplicationDto> editApplication(UUID applicationId, ProjectProposalDto proposal) {
        Actor actor = currentActor.get();
        editApplication.edit(GrantApplicationApiMapper.toCommand(applicationId, proposal, actor));
        return ResponseEntity.ok(read(new ApplicationId(applicationId), actor));
    }

    @Override
    public ResponseEntity<ApplicationDto> getApplication(UUID applicationId) {
        return ResponseEntity.ok(read(new ApplicationId(applicationId), currentActor.get()));
    }

    @Override
    public ResponseEntity<ApplicationPageDto> listApplications(
            @Nullable List<ApplicationStatusDto> status,
            @Nullable UUID fundingCallId,
            ApplicationSortDto sort,
            Integer page,
            Integer pageSize) {
        SearchApplicationsQuery query =
                GrantApplicationApiMapper.toQuery(status, fundingCallId, sort, page, pageSize, currentActor.get());
        Page<ApplicationSummary> found = searchApplications.search(query);
        return ResponseEntity.ok(
                GrantApplicationApiMapper.toDto(found, PageLinks.of(found, currentList(status, fundingCallId, sort))));
    }

    private ApplicationId create(CreateApplicationRequestDto request, Actor actor) {
        try {
            return createApplication.create(GrantApplicationApiMapper.toCommand(request, actor));
        } catch (NotFoundException e) {
            throw referenceNotFound(e, request);
        }
    }

    // A missing call or organisation is a broken reference in the body, not a missing resource at this URL.
    private static RuntimeException referenceNotFound(
            NotFoundException exception, CreateApplicationRequestDto request) {
        return switch (exception.code()) {
            case FundingCallErrorCode.FUNDING_CALL_NOT_FOUND ->
                new BadRequestProblem(InputValidationIssues.referencedResourceNotFound(
                        InEnum.BODY, "/fundingCallId", request.getFundingCallId()));
            case OrganisationErrorCode.ORGANISATION_NOT_FOUND ->
                new BadRequestProblem(InputValidationIssues.referencedResourceNotFound(
                        InEnum.BODY, "/organisationId", request.getOrganisationId()));
            default -> exception;
        };
    }

    private ApplicationDto read(ApplicationId id, Actor actor) {
        return GrantApplicationApiMapper.toDto(getApplication.get(new GetApplicationQuery(id, actor)), actor);
    }

    private static URI locationOf(ApplicationId id) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{applicationId}")
                .buildAndExpand(id.value())
                .toUri();
    }

    private static UriComponentsBuilder currentList(
            @Nullable List<ApplicationStatusDto> status, @Nullable UUID fundingCallId, ApplicationSortDto sort) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .queryParamIfPresent("status", Optional.ofNullable(status))
                .queryParamIfPresent("fundingCallId", Optional.ofNullable(fundingCallId))
                .queryParam("sort", sort);
    }
}
