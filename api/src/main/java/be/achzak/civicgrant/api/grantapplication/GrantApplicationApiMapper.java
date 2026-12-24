package be.achzak.civicgrant.api.grantapplication;

import static java.time.ZoneOffset.UTC;

import be.achzak.civicgrant.api.generated.model.ApplicationDto;
import be.achzak.civicgrant.api.generated.model.ApplicationPageDto;
import be.achzak.civicgrant.api.generated.model.ApplicationSortDto;
import be.achzak.civicgrant.api.generated.model.ApplicationStatusDto;
import be.achzak.civicgrant.api.generated.model.ApplicationSummaryDto;
import be.achzak.civicgrant.api.generated.model.CreateApplicationRequestDto;
import be.achzak.civicgrant.api.generated.model.LanguageDto;
import be.achzak.civicgrant.api.generated.model.ProjectProposalDto;
import be.achzak.civicgrant.api.generated.model.SubmissionDto;
import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.grantapplication.application.port.in.CreateApplicationCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.EditApplicationCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.SearchApplicationsQuery;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationOrder;
import be.achzak.civicgrant.core.grantapplication.application.search.ApplicationSummary;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationStatus;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.grantapplication.domain.ProjectProposal;
import be.achzak.civicgrant.core.organisation.domain.OrganisationId;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntFunction;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

final class GrantApplicationApiMapper {

    private GrantApplicationApiMapper() {}

    static CreateApplicationCommand toCommand(CreateApplicationRequestDto request, Actor actor) {
        return new CreateApplicationCommand(
                new FundingCallId(request.getFundingCallId()),
                new OrganisationId(request.getOrganisationId()),
                toDomain(request.getProposal()),
                actor);
    }

    static EditApplicationCommand toCommand(UUID applicationId, ProjectProposalDto proposal, Actor actor) {
        return new EditApplicationCommand(new ApplicationId(applicationId), toDomain(proposal), actor);
    }

    static SearchApplicationsQuery toQuery(
            @Nullable List<ApplicationStatusDto> status,
            @Nullable UUID fundingCallId,
            ApplicationSortDto sort,
            int page,
            int pageSize,
            Actor actor) {
        Set<ApplicationStatus> statuses = status == null
                ? Set.of()
                : status.stream()
                        .map(dto -> ApplicationStatus.valueOf(dto.name()))
                        .collect(Collectors.toUnmodifiableSet());
        Set<FundingCallId> fundingCalls = fundingCallId == null ? Set.of() : Set.of(new FundingCallId(fundingCallId));
        return new SearchApplicationsQuery(
                statuses, fundingCalls, toDomain(sort), new PageRequest(page, pageSize), actor);
    }

    private static ApplicationOrder toDomain(ApplicationSortDto sort) {
        return switch (sort) {
            case _UPDATED_AT -> ApplicationOrder.LAST_CHANGED_FIRST;
            case SUBMITTED_AT -> ApplicationOrder.FIRST_SUBMITTED_FIRST;
        };
    }

    static ProjectProposal toDomain(ProjectProposalDto proposal) {
        return new ProjectProposal(
                proposal.getTitle(),
                proposal.getDescription(),
                new Money(proposal.getRequestedAmount()),
                new Money(proposal.getTotalProjectBudget()),
                Language.valueOf(proposal.getLanguage().name()));
    }

    static ApplicationDto toDto(GrantApplication application) {
        ApplicationDto dto = new ApplicationDto(
                application.id().value(),
                application.reference().value(),
                application.fundingCallId().value(),
                application.organisationId().value(),
                toDto(application.status()),
                toDto(application.proposal()),
                application.documents().stream()
                        .map(SupportingDocumentApiMapper::toDto)
                        .toList(),
                application.createdAt().atOffset(UTC),
                application.updatedAt().atOffset(UTC));
        application.submittedAt().ifPresent(submittedAt -> dto.setSubmittedAt(submittedAt.atOffset(UTC)));
        application.informationRequest().map(InformationRequestApiMapper::toDto).ifPresent(dto::setInformationRequest);
        return dto;
    }

    static ApplicationPageDto toDto(Page<ApplicationSummary> page, IntFunction<URI> linkToPage) {
        ApplicationPageDto dto = new ApplicationPageDto(
                page.items().stream().map(GrantApplicationApiMapper::toDto).toList(),
                page.page(),
                page.pageSize(),
                page.total(),
                linkToPage.apply(page.page()));
        if ((long) page.page() * page.pageSize() < page.total()) {
            dto.setNext(linkToPage.apply(page.page() + 1));
        }
        if (page.page() > 1) {
            dto.setPrev(linkToPage.apply(page.page() - 1));
        }
        return dto;
    }

    static ApplicationStatusDto toDto(ApplicationStatus status) {
        return ApplicationStatusDto.valueOf(status.name());
    }

    static SubmissionDto toSubmissionDto(Instant submittedAt) {
        return new SubmissionDto(submittedAt.atOffset(UTC));
    }

    private static ProjectProposalDto toDto(ProjectProposal proposal) {
        return new ProjectProposalDto(
                proposal.title(),
                proposal.description(),
                proposal.requestedAmount().amount(),
                proposal.totalProjectBudget().amount(),
                LanguageDto.valueOf(proposal.language().name()));
    }

    private static ApplicationSummaryDto toDto(ApplicationSummary summary) {
        ApplicationSummaryDto dto = new ApplicationSummaryDto(
                summary.id().value(),
                summary.reference().value(),
                summary.fundingCallId().value(),
                summary.organisationId().value(),
                summary.organisationName(),
                toDto(summary.status()),
                summary.projectTitle(),
                summary.requestedAmount().amount(),
                summary.updatedAt().atOffset(UTC));
        if (summary.submittedAt() != null) {
            dto.setSubmittedAt(summary.submittedAt().atOffset(UTC));
        }
        if (summary.replyBy() != null) {
            dto.setReplyBy(summary.replyBy().atOffset(UTC));
        }
        return dto;
    }
}
