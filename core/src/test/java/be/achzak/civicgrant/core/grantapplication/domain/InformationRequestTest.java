package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Request for information")
class InformationRequestTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");
    private static final Instant IN_TWO_WEEKS = Instant.parse("2026-04-29T22:00:00Z");
    private static final String QUESTION = "Waar zijn de statuten van de vzw?";

    private static InformationRequest ask(String question, Instant replyBy, Instant now) {
        return InformationRequest.ask(anAssessor().id(), question, replyBy, now);
    }

    @Nested
    @DisplayName("Choosing the reply date")
    class ReplyDate {

        @ParameterizedTest(name = "{2}")
        @CsvSource({
            "2026-04-15T21:59:00Z, 2026-04-22T22:00:00Z, the seventh day from a minute before midnight",
            "2026-04-14T22:00:00Z, 2026-05-15T22:00:00Z, the thirtieth day from midnight",
            "2026-03-22T22:59:00Z, 2026-03-29T22:00:00Z, seven days in which the clocks go forward",
            "2026-10-24T22:00:00Z, 2026-11-24T23:00:00Z, thirty days in which the clocks go back"
        })
        @DisplayName("accepts the end of a day in Brussels, 7 to 30 days from today")
        void acceptsTheEndOfADaySevenToThirtyDaysFromToday(Instant now, Instant replyBy, String day) {
            // when
            InformationRequest request = ask(QUESTION, replyBy, now);

            // then
            assertThat(request).isEqualTo(new InformationRequest(anAssessor().id(), QUESTION, replyBy, now, null));
        }

        @Test
        @DisplayName("rejects the end of the sixth day")
        void rejectsTheEndOfTheSixthDay() {
            // when
            Throwable thrown = catchThrowable(() -> ask(QUESTION, Instant.parse("2026-04-21T22:00:00Z"), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("REPLY_DATE_TOO_SOON");
        }

        @Test
        @DisplayName("rejects the end of the thirty-first day")
        void rejectsTheEndOfTheThirtyFirstDay() {
            // when
            Throwable thrown = catchThrowable(() -> ask(QUESTION, Instant.parse("2026-05-16T22:00:00Z"), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("REPLY_DATE_TOO_LATE");
        }
    }

    @Nested
    @DisplayName("Writing the question")
    class Question {

        @Test
        @DisplayName("strips whitespace around the question")
        void stripsWhitespaceAroundTheQuestion() {
            // when
            InformationRequest request = ask("  " + QUESTION + "\n", IN_TWO_WEEKS, NOW);

            // then
            assertThat(request.question()).isEqualTo(QUESTION);
        }

        @Test
        @DisplayName("rejects a blank question")
        void rejectsABlankQuestion() {
            // when
            Throwable thrown = catchThrowable(() -> ask(" ", IN_TWO_WEEKS, NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("QUESTION_REQUIRED");
        }

        @Test
        @DisplayName("rejects a question longer than 4,000 characters")
        void rejectsAQuestionLongerThan4000Characters() {
            // given
            String tooLong = "a".repeat(4_001);

            // when
            Throwable thrown = catchThrowable(() -> ask(tooLong, IN_TWO_WEEKS, NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("QUESTION_TOO_LONG");
        }
    }
}
