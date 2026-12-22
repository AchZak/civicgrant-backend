package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.actor;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.aFundingCall;
import static be.achzak.civicgrant.core.grantapplication.domain.ConditionChecks.noneMet;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.REPLY_BY;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSubmittedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApplicationAwaitingInformation;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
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
                    .contains(new InformationRequest(anAssessor().id(), QUESTION, IN_TWO_WEEKS, NOW));
            assertThat(application.updatedAt()).isEqualTo(NOW);
            assertThat(application.pullEvents())
                    .containsExactly(new InformationRequested(
                            application.id(), IN_TWO_WEEKS, anAssessor().id(), NOW));
        }

        @Test
        @DisplayName("rejects a second request")
        void rejectsASecondRequest() {
            // given
            GrantApplication application = anApplicationAwaitingInformation().build();

            // when
            Throwable thrown =
                    catchThrowable(() -> application.requestInformation(QUESTION, IN_TWO_WEEKS, anAssessor(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("INFORMATION_ALREADY_REQUESTED");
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
