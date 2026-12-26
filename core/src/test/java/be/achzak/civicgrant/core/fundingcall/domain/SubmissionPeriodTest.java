package be.achzak.civicgrant.core.fundingcall.domain;

import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.CLOSES_AT;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.OPENS_AT;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Submission period")
class SubmissionPeriodTest {

    @Nested
    @DisplayName("Validation")
    class Validation {

        @Test
        @DisplayName("closes after it opens")
        void closesAfterItOpens() {
            // when
            Throwable thrown = catchThrowable(() -> new SubmissionPeriod(OPENS_AT, OPENS_AT));

            // then
            assertThatDomainException(thrown)
                    .isBusinessRuleViolation()
                    .hasCode("SUBMISSION_PERIOD_CLOSES_BEFORE_OPENING");
        }
    }

    @Nested
    @DisplayName("Status at a given moment")
    class Status {

        private final SubmissionPeriod period = new SubmissionPeriod(OPENS_AT, CLOSES_AT);

        @Test
        @DisplayName("is upcoming just before it opens")
        void isUpcomingJustBeforeItOpens() {
            // given
            Instant justBeforeOpening = OPENS_AT.minusSeconds(1);

            // when
            boolean upcoming = period.isUpcomingAt(justBeforeOpening);

            // then
            assertThat(upcoming).isTrue();
        }

        @Test
        @DisplayName("is no longer upcoming from the opening moment")
        void isNoLongerUpcomingFromTheOpeningMoment() {
            // when
            boolean upcoming = period.isUpcomingAt(OPENS_AT);

            // then
            assertThat(upcoming).isFalse();
        }

        @Test
        @DisplayName("isn't closed just before the closing moment")
        void isNotClosedJustBeforeTheClosingMoment() {
            // given
            Instant justBeforeClosing = CLOSES_AT.minusSeconds(1);

            // when
            boolean closed = period.isClosedAt(justBeforeClosing);

            // then
            assertThat(closed).isFalse();
        }

        @Test
        @DisplayName("is closed from the closing moment")
        void isClosedFromTheClosingMoment() {
            // when
            boolean closed = period.isClosedAt(CLOSES_AT);

            // then
            assertThat(closed).isTrue();
        }
    }
}
