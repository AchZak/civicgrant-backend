package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.grantapplication.domain.ConditionChecks.allMet;
import static be.achzak.civicgrant.core.grantapplication.domain.ConditionChecks.noneMet;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityCondition;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityConditionId;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("Recording an assessment")
class AssessmentTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");
    private static final Money REQUESTED = euros("8000.00");
    private static final String COMMENT = "Sterk buurtproject met een realistische begroting.";

    private static final List<EligibilityCondition> CONDITIONS = List.of(aCondition(), aCondition());

    private static EligibilityCondition aCondition() {
        return new EligibilityCondition(
                EligibilityConditionId.generate(),
                new LocalizedText("Iedereen is welkom.", "Tout le monde est bienvenu."));
    }

    private static Assessment record(Set<ConditionCheck> checks, Recommendation recommendation, String comment) {
        return Assessment.record(anAssessor().id(), CONDITIONS, checks, recommendation, comment, REQUESTED, NOW);
    }

    private static Recommendation proposing(String amount) {
        return new Recommendation.Approve(euros(amount));
    }

    @Test
    @DisplayName("accepts proposing exactly the requested amount for an eligible application")
    void acceptsProposingExactlyTheRequestedAmount() {
        // when
        Assessment assessment = record(allMet(CONDITIONS), proposing("8000.00"), COMMENT);

        // then
        assertThat(assessment)
                .isEqualTo(new Assessment(
                        anAssessor().id(), allMet(CONDITIONS), true, proposing("8000.00"), COMMENT, NOW));
    }

    @Test
    @DisplayName("finds an application that misses one condition ineligible")
    void findsAnApplicationThatMissesOneConditionIneligible() {
        // given
        Set<ConditionCheck> oneMissed = Set.of(
                new ConditionCheck(CONDITIONS.getFirst().id(), true),
                new ConditionCheck(CONDITIONS.getLast().id(), false));

        // when
        Assessment assessment = record(oneMissed, new Recommendation.Reject(), COMMENT);

        // then
        assertThat(assessment.eligible()).isFalse();
        assertThat(assessment.conditionChecks()).isEqualTo(oneMissed);
    }

    @Test
    @DisplayName("rejects recommending an ineligible application for approval")
    void rejectsRecommendingIneligibleApplicationForApproval() {
        // when
        Throwable thrown = catchThrowable(() -> record(noneMet(CONDITIONS), proposing("8000.00"), COMMENT));

        // then
        assertThatDomainException(thrown)
                .isBusinessRuleViolation()
                .hasCode("APPROVAL_RECOMMENDATION_REQUIRES_ELIGIBILITY");
    }

    static Stream<Arguments> incompleteChecks() {
        EligibilityConditionId first = CONDITIONS.getFirst().id();
        EligibilityConditionId last = CONDITIONS.getLast().id();
        return Stream.of(
                arguments(named("a condition is missing", Set.of(new ConditionCheck(first, true)))),
                arguments(named(
                        "a condition belongs to another call",
                        Set.of(
                                new ConditionCheck(first, true),
                                new ConditionCheck(aCondition().id(), true)))),
                arguments(named(
                        "a condition is both met and not met",
                        Set.of(
                                new ConditionCheck(first, true),
                                new ConditionCheck(last, true),
                                new ConditionCheck(last, false)))));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("incompleteChecks")
    @DisplayName("rejects checks that don't cover every condition of the call once")
    void rejectsChecksThatDontCoverEveryConditionOnce(Set<ConditionCheck> checks) {
        // when
        Throwable thrown = catchThrowable(() -> record(checks, new Recommendation.Reject(), COMMENT));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("CONDITION_CHECKS_INCOMPLETE");
    }

    @Test
    @DisplayName("rejects proposing zero")
    void rejectsProposingZero() {
        // when
        Throwable thrown = catchThrowable(() -> record(allMet(CONDITIONS), proposing("0.00"), COMMENT));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("PROPOSED_AMOUNT_NOT_POSITIVE");
    }

    @Test
    @DisplayName("rejects proposing one cent more than the requested amount")
    void rejectsProposingOneCentMoreThanRequested() {
        // when
        Throwable thrown = catchThrowable(() -> record(allMet(CONDITIONS), proposing("8000.01"), COMMENT));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("PROPOSED_AMOUNT_EXCEEDS_REQUESTED");
    }

    @Test
    @DisplayName("strips whitespace around the comment")
    void stripsWhitespaceAroundTheComment() {
        // when
        Assessment assessment = record(noneMet(CONDITIONS), new Recommendation.Reject(), "  " + COMMENT + "\n");

        // then
        assertThat(assessment.comment()).isEqualTo(COMMENT);
    }

    @Test
    @DisplayName("rejects a blank comment")
    void rejectsBlankComment() {
        // when
        Throwable thrown = catchThrowable(() -> record(noneMet(CONDITIONS), new Recommendation.Reject(), " "));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("ASSESSMENT_COMMENT_REQUIRED");
    }

    @Test
    @DisplayName("accepts a comment of exactly 4,000 characters")
    void acceptsCommentOfExactly4000Characters() {
        // given
        String longest = "a".repeat(4_000);

        // when
        Assessment assessment = record(noneMet(CONDITIONS), new Recommendation.Reject(), longest);

        // then
        assertThat(assessment.comment()).hasSize(4_000);
    }

    @Test
    @DisplayName("rejects a comment longer than 4,000 characters")
    void rejectsCommentLongerThan4000Characters() {
        // given
        String tooLong = "a".repeat(4_001);

        // when
        Throwable thrown = catchThrowable(() -> record(noneMet(CONDITIONS), new Recommendation.Reject(), tooLong));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("ASSESSMENT_COMMENT_TOO_LONG");
    }
}
