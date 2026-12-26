package be.achzak.civicgrant.core.fundingcall.domain;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.aDecisionMaker;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.actor;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.aFundingCall;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.Money;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallCorrected;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallEvent;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallLaunched;
import be.achzak.civicgrant.core.fundingcall.domain.event.GrantCommitted;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Funding call")
class FundingCallTest {

    private static final Instant NOW = Instant.parse("2026-07-15T10:00:00Z");

    @Nested
    @DisplayName("Committing a grant")
    class CommitGrant {

        @Test
        @DisplayName("takes the grant from the remaining budget")
        void takesTheGrantFromTheRemainingBudget() {
            // given
            FundingCall call = aFundingCall()
                    .withTotalBudget(euros("50000.00"))
                    .withCommitted(euros("30000.00"))
                    .build();

            // when
            call.commitGrant(euros("5000.00"), aDecisionMaker(), NOW);

            // then
            assertThat(call.budget().remaining()).isEqualTo(euros("15000.00"));
        }

        @Test
        @DisplayName("allows a grant of exactly the remaining budget")
        void allowsGrantOfExactlyTheRemainingBudget() {
            // given
            FundingCall call = aFundingCall()
                    .withTotalBudget(euros("50000.00"))
                    .withCommitted(euros("40000.00"))
                    .build();

            // when
            call.commitGrant(euros("10000.00"), aDecisionMaker(), NOW);

            // then
            assertThat(call.budget().remaining()).isEqualTo(Money.ZERO);
        }

        @Test
        @DisplayName("rejects a grant one cent above the remaining budget and leaves the budget untouched")
        void rejectsGrantOneCentAboveTheRemainingBudget() {
            // given
            FundingCall call = aFundingCall()
                    .withTotalBudget(euros("50000.00"))
                    .withCommitted(euros("40000.00"))
                    .build();

            // when
            Throwable thrown = catchThrowable(() -> call.commitGrant(euros("10000.01"), aDecisionMaker(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("GRANT_EXCEEDS_REMAINING_BUDGET");
            assertThat(call.budget().remaining()).isEqualTo(euros("10000.00"));
        }

        @Test
        @DisplayName("rejects a grant of zero")
        void rejectsGrantOfZero() {
            // given
            FundingCall call = aFundingCall().build();

            // when
            Throwable thrown = catchThrowable(() -> call.commitGrant(euros("0.00"), aDecisionMaker(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("GRANTED_AMOUNT_NOT_POSITIVE");
        }

        @Test
        @DisplayName("records GrantCommitted")
        void recordsGrantCommitted() {
            // given
            FundingCall call = aFundingCall().build();

            // when
            call.commitGrant(euros("5000.00"), aDecisionMaker(), NOW);

            // then
            assertThat(call.pullEvents())
                    .containsExactly(new GrantCommitted(
                            call.id(), euros("5000.00"), aDecisionMaker().id(), NOW));
        }
    }

    @Nested
    @DisplayName("Launching a call")
    class Launch {

        // The aggregate only records who launched the call; the use case checks the role.
        private static final Actor LAUNCHED_BY = actor("programme-manager-1");
        private static final FundingCallReference REFERENCE = new FundingCallReference("GRN-2027");
        private static final FundingCallAnnouncement ANNOUNCEMENT = FundingCallAnnouncement.of(
                new LocalizedText("Groene daken 2027", "Toitures vertes 2027"),
                new LocalizedText(
                        "Groene daken op verenigingsgebouwen.", "Des toitures vertes sur les locaux associatifs."),
                List.of(new LocalizedText("Het gebouw staat in Brussel.", "Le bâtiment se trouve à Bruxelles.")));
        private static final SubmissionPeriod PERIOD =
                new SubmissionPeriod(NOW.plus(Duration.ofDays(14)), NOW.plus(Duration.ofDays(120)));

        private static FundingCall launch(SubmissionPeriod period) {
            return FundingCall.launch(
                    REFERENCE, ANNOUNCEMENT, period, euros("80000.00"), euros("20000.00"), LAUNCHED_BY, NOW);
        }

        @Test
        @DisplayName("launches an unspent call, stored for the first time, with its announcement")
        void launchesAnUnspentCallWithItsAnnouncement() {
            // when
            FundingCall call = launch(PERIOD);

            // then
            assertThat(call)
                    .extracting(
                            FundingCall::reference,
                            FundingCall::title,
                            FundingCall::purpose,
                            FundingCall::conditions,
                            FundingCall::submissionPeriod,
                            FundingCall::budget,
                            FundingCall::version,
                            FundingCall::createdAt)
                    .containsExactly(
                            REFERENCE,
                            ANNOUNCEMENT.title(),
                            ANNOUNCEMENT.purpose(),
                            ANNOUNCEMENT.conditions(),
                            PERIOD,
                            new BudgetEnvelope(euros("80000.00"), Money.ZERO, euros("20000.00")),
                            0L,
                            NOW);
        }

        @Test
        @DisplayName("records FundingCallLaunched with the reference, the total budget, the actor and the moment")
        void recordsFundingCallLaunched() {
            // when
            FundingCall call = launch(PERIOD);

            // then
            assertThat(call.pullEvents())
                    .containsExactly(
                            new FundingCallLaunched(call.id(), REFERENCE, euros("80000.00"), LAUNCHED_BY.id(), NOW));
        }

        @Test
        @DisplayName("allows a call that is open from the moment it's launched")
        void allowsCallThatIsOpenFromTheMomentItsLaunched() {
            // given
            SubmissionPeriod openNow = new SubmissionPeriod(NOW.minus(Duration.ofDays(1)), NOW.plusSeconds(1));

            // when
            FundingCall call = launch(openNow);

            // then
            assertThat(call.submissionPeriod()).isEqualTo(openNow);
        }

        @Test
        @DisplayName("rejects a call that closes at the moment it's launched")
        void rejectsCallThatClosesAtTheMomentItsLaunched() {
            // given
            SubmissionPeriod closingNow = new SubmissionPeriod(NOW.minus(Duration.ofDays(30)), NOW);

            // when
            Throwable thrown = catchThrowable(() -> launch(closingNow));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("FUNDING_CALL_ALREADY_CLOSED");
        }

        @Test
        @DisplayName("rejects a cap per application above the total budget")
        void rejectsCapPerApplicationAboveTheTotalBudget() {
            // when
            Throwable thrown = catchThrowable(() -> FundingCall.launch(
                    REFERENCE, ANNOUNCEMENT, PERIOD, euros("20000.00"), euros("20000.01"), LAUNCHED_BY, NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("CAP_PER_APPLICATION_EXCEEDS_BUDGET");
        }
    }

    @Nested
    @DisplayName("Correcting a call")
    class Correct {

        private static final Actor CORRECTED_BY = actor("programme-manager-1");
        private static final SubmissionPeriod NEW_PERIOD =
                new SubmissionPeriod(NOW.plus(Duration.ofDays(20)), NOW.plus(Duration.ofDays(140)));

        private final FundingCallAnnouncement newAnnouncement = FundingCallAnnouncement.of(
                new LocalizedText("Groene daken 2028", "Toitures vertes 2028"),
                new LocalizedText("Groene daken op scholen.", "Des toitures vertes sur les écoles."),
                List.of(new LocalizedText("De school ligt in Brussel.", "L'école se trouve à Bruxelles.")));

        private FundingCall callOpeningAt(Instant opensAt) {
            return aFundingCall()
                    .withSubmissionPeriod(opensAt, NOW.plus(Duration.ofDays(90)))
                    .build();
        }

        private void correct(FundingCall call, SubmissionPeriod period) {
            call.correct(newAnnouncement, period, euros("90000.00"), euros("30000.00"), CORRECTED_BY, NOW);
        }

        @Test
        @DisplayName("replaces everything but the reference until just before the call opens")
        void replacesEverythingButTheReferenceUntilJustBeforeTheCallOpens() {
            // given
            FundingCall call = callOpeningAt(NOW.plusSeconds(1));

            // when
            correct(call, NEW_PERIOD);

            // then
            assertThat(call)
                    .extracting(
                            FundingCall::reference,
                            FundingCall::announcement,
                            FundingCall::submissionPeriod,
                            FundingCall::budget)
                    .containsExactly(
                            new FundingCallReference("NBH-2026"),
                            newAnnouncement,
                            NEW_PERIOD,
                            BudgetEnvelope.unspent(euros("90000.00"), euros("30000.00")));
            assertThat(call.pullEvents())
                    .containsExactly(new FundingCallCorrected(call.id(), euros("90000.00"), CORRECTED_BY.id(), NOW));
        }

        @Test
        @DisplayName("refuses a correction from the moment the call opens")
        void refusesACorrectionFromTheMomentTheCallOpens() {
            // given
            FundingCall call = callOpeningAt(NOW);

            // when
            Throwable thrown = catchThrowable(() -> correct(call, NEW_PERIOD));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("FUNDING_CALL_ALREADY_OPEN");
        }

        @Test
        @DisplayName("rejects a closing date that has passed")
        void rejectsAClosingDateThatHasPassed() {
            // given
            FundingCall call = callOpeningAt(NOW.plusSeconds(1));
            SubmissionPeriod closed = new SubmissionPeriod(NOW.minus(Duration.ofDays(30)), NOW);

            // when
            Throwable thrown = catchThrowable(() -> correct(call, closed));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("FUNDING_CALL_ALREADY_CLOSED");
        }
    }

    @Nested
    @DisplayName("Restoring")
    class Restore {

        @Test
        @DisplayName("records no events")
        void restoredCallHasNoEvents() {
            // given
            FundingCall call = aFundingCall().build();

            // when
            List<FundingCallEvent> events = call.pullEvents();

            // then
            assertThat(events).isEmpty();
        }
    }
}
