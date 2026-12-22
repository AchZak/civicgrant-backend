package be.achzak.civicgrant.api.fundingcall;

import static java.time.ZoneOffset.UTC;

import be.achzak.civicgrant.api.generated.model.CorrectFundingCallRequestDto;
import be.achzak.civicgrant.api.generated.model.EligibilityConditionDto;
import be.achzak.civicgrant.api.generated.model.FundingCallCollectionDto;
import be.achzak.civicgrant.api.generated.model.FundingCallDto;
import be.achzak.civicgrant.api.generated.model.FundingCallStatusDto;
import be.achzak.civicgrant.api.generated.model.LocalizedTextDto;
import be.achzak.civicgrant.api.generated.model.OpenFundingCallRequestDto;
import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.OpenFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityCondition;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import java.util.List;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

final class FundingCallApiMapper {

    private FundingCallApiMapper() {}

    static OpenFundingCallCommand toCommand(OpenFundingCallRequestDto request, Actor actor) {
        return new OpenFundingCallCommand(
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

    static ListFundingCallsQuery toQuery(@Nullable FundingCallStatusDto status, Actor actor) {
        return new ListFundingCallsQuery(status == null ? FundingCallStatus.OPEN : toDomain(status), actor);
    }

    static FundingCallStatus toDomain(FundingCallStatusDto status) {
        return FundingCallStatus.valueOf(status.name());
    }

    static FundingCallCollectionDto toDto(List<FundingCall> fundingCalls) {
        return new FundingCallCollectionDto(
                fundingCalls.stream().map(FundingCallApiMapper::toDto).toList());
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
