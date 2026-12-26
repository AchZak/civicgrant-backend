package be.achzak.civicgrant.persistence.fundingcall;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.fundingcall.domain.BudgetEnvelope;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityCondition;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityConditionId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallAnnouncement;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import java.util.List;
import java.util.stream.IntStream;

final class FundingCallJpaMapper {

    private FundingCallJpaMapper() {}

    static FundingCall toDomain(FundingCallJpaEntity entity) {
        return FundingCall.restore(
                new FundingCallId(entity.getId()),
                new FundingCallReference(entity.getReference()),
                new FundingCallAnnouncement(
                        new LocalizedText(entity.getTitleNl(), entity.getTitleFr()),
                        new LocalizedText(entity.getPurposeNl(), entity.getPurposeFr()),
                        entity.getConditions().stream()
                                .map(FundingCallJpaMapper::toDomain)
                                .toList()),
                new SubmissionPeriod(entity.getOpensAt(), entity.getClosesAt()),
                new BudgetEnvelope(
                        new Money(entity.getTotalBudget()),
                        new Money(entity.getCommittedAmount()),
                        new Money(entity.getMaxAmountPerApplication())),
                entity.getVersion(),
                entity.getCreatedAt());
    }

    static FundingCallJpaEntity toEntity(FundingCall fundingCall) {
        return FundingCallJpaEntity.builder()
                .id(fundingCall.id().value())
                .reference(fundingCall.reference().value())
                .titleNl(fundingCall.title().nl())
                .titleFr(fundingCall.title().fr())
                .purposeNl(fundingCall.purpose().nl())
                .purposeFr(fundingCall.purpose().fr())
                .conditions(toEntities(fundingCall.conditions()))
                .opensAt(fundingCall.submissionPeriod().opensAt())
                .closesAt(fundingCall.submissionPeriod().closesAt())
                .totalBudget(fundingCall.budget().total().amount())
                .committedAmount(fundingCall.budget().committed().amount())
                .maxAmountPerApplication(
                        fundingCall.budget().capPerApplication().amount())
                .createdAt(fundingCall.createdAt())
                .build();
    }

    private static EligibilityCondition toDomain(EligibilityConditionJpaEntity entity) {
        return new EligibilityCondition(
                new EligibilityConditionId(entity.getId()), new LocalizedText(entity.getTextNl(), entity.getTextFr()));
    }

    private static List<EligibilityConditionJpaEntity> toEntities(List<EligibilityCondition> conditions) {
        return IntStream.range(0, conditions.size())
                .mapToObj(position -> toEntity(conditions.get(position), position))
                .toList();
    }

    private static EligibilityConditionJpaEntity toEntity(EligibilityCondition condition, int position) {
        return new EligibilityConditionJpaEntity(
                condition.id().value(),
                position,
                condition.text().nl(),
                condition.text().fr());
    }

    static void update(FundingCallJpaEntity entity, FundingCall fundingCall) {
        entity.setTitleNl(fundingCall.title().nl());
        entity.setTitleFr(fundingCall.title().fr());
        entity.setPurposeNl(fundingCall.purpose().nl());
        entity.setPurposeFr(fundingCall.purpose().fr());
        entity.setOpensAt(fundingCall.submissionPeriod().opensAt());
        entity.setClosesAt(fundingCall.submissionPeriod().closesAt());
        entity.setTotalBudget(fundingCall.budget().total().amount());
        entity.setCommittedAmount(fundingCall.budget().committed().amount());
        entity.setMaxAmountPerApplication(
                fundingCall.budget().capPerApplication().amount());
        updateConditions(entity.getConditions(), fundingCall.conditions());
    }

    private static void updateConditions(
            List<EligibilityConditionJpaEntity> stored, List<EligibilityCondition> conditions) {
        stored.removeIf(condition -> condition.getPosition() >= conditions.size());
        for (EligibilityConditionJpaEntity condition : stored) {
            LocalizedText text = conditions.get(condition.getPosition()).text();
            condition.setTextNl(text.nl());
            condition.setTextFr(text.fr());
        }
        for (int position = stored.size(); position < conditions.size(); position++) {
            stored.add(toEntity(conditions.get(position), position));
        }
    }
}
