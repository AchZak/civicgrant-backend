package be.achzak.civicgrant.core.fundingcall.domain;

import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Funding call announcement")
class FundingCallAnnouncementTest {

    private static final LocalizedText TITLE = new LocalizedText("Groene daken 2027", "Toitures vertes 2027");
    private static final LocalizedText PURPOSE = new LocalizedText(
            "Groene daken op verenigingsgebouwen.", "Des toitures vertes sur les locaux associatifs.");
    private static final LocalizedText CONDITION =
            new LocalizedText("Het gebouw staat in Brussel.", "Le bâtiment se trouve à Bruxelles.");

    @Test
    @DisplayName("trims every text and gives each condition its own id")
    void trimsEveryTextAndGivesEachConditionItsOwnId() {
        // when
        FundingCallAnnouncement announcement =
                FundingCallAnnouncement.of(padded(TITLE), padded(PURPOSE), List.of(padded(CONDITION), CONDITION));

        // then
        assertThat(announcement.title()).isEqualTo(TITLE);
        assertThat(announcement.purpose()).isEqualTo(PURPOSE);
        assertThat(announcement.conditions())
                .extracting(EligibilityCondition::text)
                .containsExactly(CONDITION, CONDITION);
        assertThat(announcement.conditions())
                .extracting(EligibilityCondition::id)
                .doesNotHaveDuplicates();
    }

    @Test
    @DisplayName("allows the longest texts and the most conditions")
    void allowsTheLongestTextsAndTheMostConditions() {
        // given
        List<LocalizedText> conditions = Collections.nCopies(10, textOf(500, 500));

        // when
        FundingCallAnnouncement announcement =
                FundingCallAnnouncement.of(textOf(200, 200), textOf(2_000, 2_000), conditions);

        // then
        assertThat(announcement.conditions()).hasSize(10);
    }

    @ParameterizedTest(name = "{0} characters in Dutch, {1} in French")
    @DisplayName("rejects a title above 200 characters in either language")
    @CsvSource({"201, 200", "200, 201"})
    void rejectsATitleAbove200Characters(int dutchLength, int frenchLength) {
        // when
        Throwable thrown = catchThrowable(
                () -> FundingCallAnnouncement.of(textOf(dutchLength, frenchLength), PURPOSE, List.of(CONDITION)));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("FUNDING_CALL_TITLE_TOO_LONG");
    }

    @Test
    @DisplayName("rejects a purpose of 2001 characters")
    void rejectsAPurposeOf2001Characters() {
        // when
        Throwable thrown =
                catchThrowable(() -> FundingCallAnnouncement.of(TITLE, textOf(2_001, 2_000), List.of(CONDITION)));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("FUNDING_CALL_PURPOSE_TOO_LONG");
    }

    @Test
    @DisplayName("rejects a condition of 501 characters")
    void rejectsAConditionOf501Characters() {
        // when
        Throwable thrown = catchThrowable(() -> FundingCallAnnouncement.of(TITLE, PURPOSE, List.of(textOf(501, 500))));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("ELIGIBILITY_CONDITION_TOO_LONG");
    }

    @Test
    @DisplayName("rejects an announcement without conditions")
    void rejectsAnAnnouncementWithoutConditions() {
        // when
        Throwable thrown = catchThrowable(() -> FundingCallAnnouncement.of(TITLE, PURPOSE, List.of()));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("ELIGIBILITY_CONDITION_REQUIRED");
    }

    @Test
    @DisplayName("rejects an eleventh condition")
    void rejectsAnEleventhCondition() {
        // when
        Throwable thrown =
                catchThrowable(() -> FundingCallAnnouncement.of(TITLE, PURPOSE, Collections.nCopies(11, CONDITION)));

        // then
        assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("TOO_MANY_ELIGIBILITY_CONDITIONS");
    }

    @Test
    @DisplayName("keeps the id of a condition that stays in its place when corrected")
    void keepsTheIdOfAConditionThatStaysInItsPlace() {
        // given
        LocalizedText reworded = new LocalizedText("Het gebouw staat in Gent.", "Le bâtiment se trouve à Gand.");
        FundingCallAnnouncement announcement = FundingCallAnnouncement.of(TITLE, PURPOSE, List.of(CONDITION));

        // when
        FundingCallAnnouncement corrected = announcement.correctedTo(TITLE, PURPOSE, List.of(reworded, CONDITION));

        // then
        assertThat(corrected.conditions())
                .extracting(EligibilityCondition::text)
                .containsExactly(reworded, CONDITION);
        assertThat(corrected.conditions().getFirst().id())
                .isEqualTo(announcement.conditions().getFirst().id());
    }

    private static LocalizedText padded(LocalizedText text) {
        return new LocalizedText(" " + text.nl() + " ", " " + text.fr() + " ");
    }

    private static LocalizedText textOf(int dutchLength, int frenchLength) {
        return new LocalizedText("d".repeat(dutchLength), "f".repeat(frenchLength));
    }
}
