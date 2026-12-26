package be.achzak.civicgrant.core.fundingcall.domain;

import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.ELIGIBILITY_CONDITION_REQUIRED;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.FUNDING_CALL_PURPOSE_TOO_LONG;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.FUNDING_CALL_TITLE_TOO_LONG;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallErrorCode.TOO_MANY_ELIGIBILITY_CONDITIONS;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.error.BusinessRuleViolationException;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;

public record FundingCallAnnouncement(
        LocalizedText title, LocalizedText purpose, List<EligibilityCondition> conditions) {

    public static final int MAX_TITLE_LENGTH = 200;
    public static final int MAX_PURPOSE_LENGTH = 2_000;
    public static final int MAX_CONDITIONS = 10;

    public FundingCallAnnouncement {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(purpose, "purpose");
        conditions = List.copyOf(Objects.requireNonNull(conditions, "conditions"));
        title = BoundedText.strip(title, MAX_TITLE_LENGTH, FUNDING_CALL_TITLE_TOO_LONG);
        purpose = BoundedText.strip(purpose, MAX_PURPOSE_LENGTH, FUNDING_CALL_PURPOSE_TOO_LONG);
        if (conditions.isEmpty()) {
            throw new BusinessRuleViolationException(
                    ELIGIBILITY_CONDITION_REQUIRED, "A funding call has at least one eligibility condition");
        }
        if (conditions.size() > MAX_CONDITIONS) {
            throw new BusinessRuleViolationException(
                    TOO_MANY_ELIGIBILITY_CONDITIONS,
                    "A funding call has at most " + MAX_CONDITIONS + " eligibility conditions");
        }
    }

    public static FundingCallAnnouncement of(
            LocalizedText title, LocalizedText purpose, List<LocalizedText> conditions) {
        return new FundingCallAnnouncement(
                title,
                purpose,
                conditions.stream()
                        .map(text -> new EligibilityCondition(EligibilityConditionId.generate(), text))
                        .toList());
    }

    // A condition keeps its id by its place in the list.
    public FundingCallAnnouncement correctedTo(
            LocalizedText newTitle, LocalizedText newPurpose, List<LocalizedText> newConditions) {
        return new FundingCallAnnouncement(
                newTitle,
                newPurpose,
                IntStream.range(0, newConditions.size())
                        .mapToObj(place -> new EligibilityCondition(idAt(place), newConditions.get(place)))
                        .toList());
    }

    private EligibilityConditionId idAt(int place) {
        return place < conditions.size() ? conditions.get(place).id() : EligibilityConditionId.generate();
    }
}
