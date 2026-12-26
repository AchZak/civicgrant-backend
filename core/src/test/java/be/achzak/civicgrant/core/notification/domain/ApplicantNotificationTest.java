package be.achzak.civicgrant.core.notification.domain;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.aDecisionMaker;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aRejectedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSubmittedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApplicationAwaitingInformation;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApprovedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.ProjectProposalBuilder.aProjectProposal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Named.named;

import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationReference;
import be.achzak.civicgrant.core.grantapplication.domain.DocumentId;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import be.achzak.civicgrant.core.grantapplication.domain.Language;
import be.achzak.civicgrant.core.grantapplication.domain.Recommendation;
import be.achzak.civicgrant.core.grantapplication.domain.RejectionGround;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationApproved;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationCreated;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationEdited;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationRejected;
import be.achzak.civicgrant.core.grantapplication.domain.event.ApplicationSubmitted;
import be.achzak.civicgrant.core.grantapplication.domain.event.AssessmentRecorded;
import be.achzak.civicgrant.core.grantapplication.domain.event.DocumentAttached;
import be.achzak.civicgrant.core.grantapplication.domain.event.DocumentRemoved;
import be.achzak.civicgrant.core.grantapplication.domain.event.GrantApplicationEvent;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationProvided;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationRequested;
import be.achzak.civicgrant.core.organisation.domain.OrganisationId;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("Applicant notification")
class ApplicantNotificationTest {

    private static final ApplicationId APPLICATION =
            new ApplicationId(UUID.fromString("0f6e1d1c-0001-4000-8000-000000000001"));
    private static final ApplicationReference REFERENCE = new ApplicationReference("CG-2026-000042");
    private static final Instant NOW = Instant.parse("2026-05-18T09:30:00Z");

    @Test
    @DisplayName("tells the applicant their application was received when they submit it")
    void tellsTheApplicantTheirApplicationWasReceived() {
        // given
        GrantApplication application =
                aSubmittedApplication().withId(APPLICATION).build();
        ApplicationSubmitted submitted = new ApplicationSubmitted(
                APPLICATION, euros("8000.00"), anApplicant().id(), NOW);

        // when
        Optional<ApplicantNotification> notification = ApplicantNotification.from(submitted, application);

        // then
        assertThat(notification)
                .get()
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(aNotification(NotificationKind.APPLICATION_RECEIVED));
    }

    @Test
    @DisplayName("tells the applicant, not the assessor, that information is missing")
    void tellsTheApplicantThatInformationIsMissing() {
        // given
        GrantApplication application =
                anApplicationAwaitingInformation().withId(APPLICATION).build();
        InformationRequested requested =
                new InformationRequested(APPLICATION, NOW, anAssessor().id(), NOW);

        // when
        Optional<ApplicantNotification> notification = ApplicantNotification.from(requested, application);

        // then
        assertThat(notification)
                .get()
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(aNotification(NotificationKind.INFORMATION_REQUESTED));
    }

    @Test
    @DisplayName("tells the applicant, not the decision maker, that a decision on an approval is available")
    void tellsTheApplicantADecisionIsAvailableOnAnApproval() {
        // given
        GrantApplication application =
                anApprovedApplication().withId(APPLICATION).build();
        ApplicationApproved approved = new ApplicationApproved(
                APPLICATION, euros("8000.00"), aDecisionMaker().id(), NOW);

        // when
        Optional<ApplicantNotification> notification = ApplicantNotification.from(approved, application);

        // then
        assertThat(notification)
                .get()
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(aNotification(NotificationKind.DECISION_AVAILABLE));
    }

    @Test
    @DisplayName("tells the applicant a decision is available on a rejection, the same as on an approval")
    void tellsTheApplicantADecisionIsAvailableOnARejection() {
        // given
        GrantApplication application =
                aRejectedApplication().withId(APPLICATION).build();
        ApplicationRejected rejected = new ApplicationRejected(
                APPLICATION,
                RejectionGround.INSUFFICIENT_QUALITY,
                aDecisionMaker().id(),
                NOW);

        // when
        Optional<ApplicantNotification> notification = ApplicantNotification.from(rejected, application);

        // then
        assertThat(notification)
                .get()
                .usingRecursiveComparison()
                .ignoringFields("id")
                .isEqualTo(aNotification(NotificationKind.DECISION_AVAILABLE));
    }

    @Test
    @DisplayName("speaks the language the application was written in")
    void speaksTheLanguageOfTheApplication() {
        // given
        GrantApplication application = aSubmittedApplication()
                .withId(APPLICATION)
                .withProposal(aProjectProposal().withLanguage(Language.FR).build())
                .build();
        ApplicationSubmitted submitted = new ApplicationSubmitted(
                APPLICATION, euros("8000.00"), anApplicant().id(), NOW);

        // when
        Optional<ApplicantNotification> notification = ApplicantNotification.from(submitted, application);

        // then
        assertThat(notification).map(ApplicantNotification::language).contains(Language.FR);
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("stepsTheApplicantIsNotToldAbout")
    @DisplayName("tells the applicant nothing about the other steps")
    void tellsTheApplicantNothingAboutTheOtherSteps(GrantApplicationEvent event) {
        // given
        GrantApplication application =
                aSubmittedApplication().withId(APPLICATION).build();

        // when
        Optional<ApplicantNotification> notification = ApplicantNotification.from(event, application);

        // then
        assertThat(notification).isEmpty();
    }

    @Test
    @DisplayName("refuses an event about another application")
    void refusesAnEventAboutAnotherApplication() {
        // given
        GrantApplication application = aSubmittedApplication().build();
        ApplicationSubmitted submitted = new ApplicationSubmitted(
                APPLICATION, euros("8000.00"), anApplicant().id(), NOW);

        // when
        Throwable thrown = catchThrowable(() -> ApplicantNotification.from(submitted, application));

        // then
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
    }

    private static ApplicantNotification aNotification(NotificationKind kind) {
        return new ApplicantNotification(
                NotificationId.generate(),
                kind,
                APPLICATION,
                REFERENCE,
                anApplicant().id(),
                Language.NL,
                NOW);
    }

    static Stream<Named<GrantApplicationEvent>> stepsTheApplicantIsNotToldAbout() {
        DocumentId document = DocumentId.generate();
        return Stream.of(
                named(
                        "creation",
                        new ApplicationCreated(
                                APPLICATION,
                                FundingCallId.generate(),
                                OrganisationId.generate(),
                                anApplicant().id(),
                                NOW)),
                named(
                        "edit",
                        new ApplicationEdited(
                                APPLICATION, euros("9000.00"), anApplicant().id(), NOW)),
                named(
                        "attached document",
                        new DocumentAttached(
                                APPLICATION, document, anApplicant().id(), NOW)),
                named(
                        "removed document",
                        new DocumentRemoved(APPLICATION, document, anApplicant().id(), NOW)),
                named(
                        "reply",
                        new InformationProvided(APPLICATION, anApplicant().id(), NOW)),
                named(
                        "assessment",
                        new AssessmentRecorded(
                                APPLICATION,
                                true,
                                new Recommendation.Approve(euros("8000.00")),
                                anAssessor().id(),
                                NOW)));
    }
}
