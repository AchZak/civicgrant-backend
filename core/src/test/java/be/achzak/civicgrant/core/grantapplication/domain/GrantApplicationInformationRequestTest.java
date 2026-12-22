package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.actor;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.aFundingCall;
import static be.achzak.civicgrant.core.grantapplication.domain.ConditionChecks.noneMet;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.INFORMATION_REQUESTED_AT;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.REPLY_BY;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSubmittedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApplicationAwaitingInformation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationProvided;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationRequested;
import java.time.Instant;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Missing information about a grant application")
class GrantApplicationInformationRequestTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");
    private static final Instant IN_TWO_WEEKS = Instant.parse("2026-04-29T22:00:00Z");
    private static final String QUESTION = "Waar zijn de statuten van de vzw?";

    @Nested
    @DisplayName("Requesting information")
    class Requesting {

        @Test
        @DisplayName("makes the submitted application wait for the applicant's reply")
        void makesTheSubmittedApplicationWaitForTheReply() {
            // given
            GrantApplication application = aSubmittedApplication().build();

            // when
            application.requestInformation(QUESTION, IN_TWO_WEEKS, anAssessor(), NOW);

            // then
            assertThat(application.status()).isEqualTo(ApplicationStatus.INFORMATION_REQUESTED);
            assertThat(application.informationRequest())
                    .contains(new InformationRequest(anAssessor().id(), QUESTION, IN_TWO_WEEKS, NOW, null));
            assertThat(application.updatedAt()).isEqualTo(NOW);
            assertThat(application.pullEvents())
                    .containsExactly(new InformationRequested(
                            application.id(), IN_TWO_WEEKS, anAssessor().id(), NOW));
        }

        @Test
        @DisplayName("forbids the applicant to question their own application")
        void forbidsTheApplicantToQuestionTheirOwnApplication() {
            // given
            GrantApplication application = aSubmittedApplication().build();
            Actor applicantWhoAlsoAssesses = actor("applicant-1", Role.APPLICANT, Role.ASSESSOR);

            // when
            Throwable thrown = catchThrowable(
                    () -> application.requestInformation(QUESTION, IN_TWO_WEEKS, applicantWhoAlsoAssesses, NOW));

            // then
            assertThatDomainException(thrown).isForbidden().hasCode("CONFLICT_OF_INTEREST");
        }
    }

    @Nested
    @DisplayName("Replying")
    class Replying {

        private static final String ANSWER = "De statuten zitten bij de documenten.";

        private final GrantApplication application =
                anApplicationAwaitingInformation().build();

        @Test
        @DisplayName("gives the application back to the assessor with the answer")
        void givesTheApplicationBackToTheAssessorWithTheAnswer() {
            // when
            application.replyToInformationRequest("  " + ANSWER + "\n", anApplicant(), NOW);

            // then
            assertThat(application.status()).isEqualTo(ApplicationStatus.SUBMITTED);
            assertThat(application.informationRequest())
                    .contains(new InformationRequest(
                            anAssessor().id(),
                            QUESTION,
                            REPLY_BY,
                            INFORMATION_REQUESTED_AT,
                            new InformationReply(ANSWER, NOW)));
            assertThat(application.updatedAt()).isEqualTo(NOW);
            assertThat(application.pullEvents())
                    .containsExactly(new InformationProvided(
                            application.id(), anApplicant().id(), NOW));
        }

        @Test
        @DisplayName("is still possible after the reply date, as long as nobody assessed the application")
        void isStillPossibleAfterTheReplyDate() {
            // when
            application.replyToInformationRequest(ANSWER, anApplicant(), REPLY_BY.plusSeconds(1));

            // then
            assertThat(application.status()).isEqualTo(ApplicationStatus.SUBMITTED);
        }

        @Test
        @DisplayName("is up to the application's own applicant")
        void isUpToTheApplicationsOwnApplicant() {
            // given
            Actor assessorWhoAlsoApplies = actor("assessor-1", Role.APPLICANT, Role.ASSESSOR);

            // when
            Throwable thrown =
                    catchThrowable(() -> application.replyToInformationRequest(ANSWER, assessorWhoAlsoApplies, NOW));

            // then
            assertThatDomainException(thrown).isForbidden().hasCode("NOT_THE_APPLICANT");
        }

        @Test
        @DisplayName("rejects a second reply")
        void rejectsASecondReply() {
            // given
            application.replyToInformationRequest(ANSWER, anApplicant(), NOW);

            // when
            Throwable thrown = catchThrowable(() -> application.replyToInformationRequest(ANSWER, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("INFORMATION_NOT_AWAITED");
        }

        @Test
        @DisplayName("rejects a blank answer")
        void rejectsABlankAnswer() {
            // when
            Throwable thrown = catchThrowable(() -> application.replyToInformationRequest(" ", anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("ANSWER_REQUIRED");
        }

        @Test
        @DisplayName("rejects an answer longer than 4,000 characters")
        void rejectsAnAnswerLongerThan4000Characters() {
            // given
            String tooLong = "a".repeat(4_001);

            // when
            Throwable thrown = catchThrowable(() -> application.replyToInformationRequest(tooLong, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("ANSWER_TOO_LONG");
        }

        @Test
        @DisplayName("rules out asking a second question")
        void rulesOutASecondQuestion() {
            // given
            application.replyToInformationRequest(ANSWER, anApplicant(), NOW);

            // when
            Throwable thrown =
                    catchThrowable(() -> application.requestInformation(QUESTION, IN_TWO_WEEKS, anAssessor(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("INFORMATION_ALREADY_REQUESTED");
        }
    }

    @Nested
    @DisplayName("Assessing without a reply")
    class AssessingWithoutAReply {

        private final FundingCall call = aFundingCall().build();
        private final GrantApplication application =
                anApplicationAwaitingInformation().forCall(call).build();

        private void assessAt(Instant moment) {
            application.recordAssessment(
                    call,
                    noneMet(call.conditions()),
                    new Recommendation.Reject(),
                    "De statuten ontbreken.",
                    anAssessor(),
                    moment);
        }

        @Test
        @DisplayName("is refused while the applicant can still reply")
        void isRefusedWhileTheApplicantCanStillReply() {
            // when
            Throwable thrown = catchThrowable(() -> assessAt(REPLY_BY.minusSeconds(1)));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("INFORMATION_STILL_AWAITED");
        }

        @Test
        @DisplayName("is possible from the moment the reply date has passed")
        void isPossibleFromTheMomentTheReplyDateHasPassed() {
            // when
            assessAt(REPLY_BY);

            // then
            assertThat(application.status()).isEqualTo(ApplicationStatus.ASSESSED);
        }
    }
}
