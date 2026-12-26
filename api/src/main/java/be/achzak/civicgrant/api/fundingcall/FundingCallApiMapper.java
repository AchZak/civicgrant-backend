package be.achzak.civicgrant.api.fundingcall;

import static java.time.ZoneOffset.UTC;

import be.achzak.civicgrant.api.generated.model.CorrectFundingCallRequestDto;
import be.achzak.civicgrant.api.generated.model.EligibilityConditionDto;
import be.achzak.civicgrant.api.generated.model.FundingCallDto;
import be.achzak.civicgrant.api.generated.model.FundingCallPageDto;
import be.achzak.civicgrant.api.generated.model.FundingCallStatusDto;
import be.achzak.civicgrant.api.generated.model.FundingCallSummaryDto;
import be.achzak.civicgrant.api.generated.model.LaunchFundingCallRequestDto;
import be.achzak.civicgrant.api.generated.model.LocalizedTextDto;
import be.achzak.civicgrant.api.paging.PageLinks;
import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.LaunchFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.SearchFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityCondition;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jspecify.annotations.Nullable;

final class FundingCallApiMapper {

    private FundingCallApiMapper() {}

    static LaunchFundingCallCommand toCommand(LaunchFundingCallRequestDto request, Actor actor) {
        return new LaunchFundingCallCommand(
                FundingCallReference.parse(request.getReference()),
                toDomain(request.getTitle()),
                toDomain(request.getPurpose()),
                request.getConditions().stream()
                        .map(FundingCallApiMapper::toDomain)
                        .toList(),
                new SubmissionPeriod(
                        request.getOpensAt().toInstant(), request.getClosesAt().toInstant()),
                new Money(request.getTotalBudget()),
                new Money(request.getMaxAmountPerApplication()),
                actor);
    }

    static CorrectFundingCallCommand toCommand(UUID fundingCallId, CorrectFundingCallRequestDto request, Actor actor) {
        return new CorrectFundingCallCommand(
                new FundingCallId(fundingCallId),
                toDomain(request.getTitle()),
                toDomain(request.getPurpose()),
                request.getConditions().stream()
                        .map(FundingCallApiMapper::toDomain)
                        .toList(),
                new SubmissionPeriod(
                        request.getOpensAt().toInstant(), request.getClosesAt().toInstant()),
                new Money(request.getTotalBudget()),
                new Money(request.getMaxAmountPerApplication()),
                actor);
    }

    static SearchFundingCallsQuery toQuery(
            @Nullable List<FundingCallStatusDto> status, int page, int pageSize, Actor actor) {
        Set<FundingCallStatus> statuses = status == null
                ? Set.of()
                : status.stream()
                        .map(dto -> FundingCallStatus.valueOf(dto.name()))
                        .collect(Collectors.toUnmodifiableSet());
        return new SearchFundingCallsQuery(statuses, new PageRequest(page, pageSize), actor);
    }

    static FundingCallPageDto toDto(Page<FundingCallSummary> page, PageLinks links) {
        FundingCallPageDto dto = new FundingCallPageDto(
                page.items().stream().map(FundingCallApiMapper::toDto).toList(),
                page.page(),
                page.pageSize(),
                page.total(),
                links.self());
        dto.setNext(links.next());
        dto.setPrev(links.prev());
        return dto;
    }

    static FundingCallDto toDto(FundingCall fundingCall) {
        return new FundingCallDto(
                fundingCall.id().value(),
                fundingCall.reference().value(),
                toDto(fundingCall.title()),
                toDto(fundingCall.purpose()),
                fundingCall.conditions().stream()
                        .map(FundingCallApiMapper::toDto)
                        .toList(),
                fundingCall.submissionPeriod().opensAt().atOffset(UTC),
                fundingCall.submissionPeriod().closesAt().atOffset(UTC),
                fundingCall.budget().capPerApplication().amount(),
                fundingCall.budget().total().amount(),
                fundingCall.budget().committed().amount(),
                fundingCall.budget().remaining().amount());
    }

    private static FundingCallSummaryDto toDto(FundingCallSummary summary) {
        return new FundingCallSummaryDto(
                summary.id().value(),
                summary.reference().value(),
                toDto(summary.title()),
                summary.submissionPeriod().opensAt().atOffset(UTC),
                summary.submissionPeriod().closesAt().atOffset(UTC),
                summary.budget().capPerApplication().amount(),
                summary.budget().total().amount(),
                summary.budget().committed().amount(),
                summary.budget().remaining().amount());
    }

    private static EligibilityConditionDto toDto(EligibilityCondition condition) {
        return new EligibilityConditionDto(condition.id().value(), toDto(condition.text()));
    }

    private static LocalizedText toDomain(LocalizedTextDto text) {
        return new LocalizedText(text.getNl(), text.getFr());
    }

    private static LocalizedTextDto toDto(LocalizedText text) {
        return new LocalizedTextDto(text.nl(), text.fr());
    }
}
