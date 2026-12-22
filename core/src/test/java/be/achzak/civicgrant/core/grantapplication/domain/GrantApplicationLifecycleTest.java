package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.aDecisionMaker;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.aFundingCall;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.INFORMATION_REQUESTED_AT;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aDraftApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aRejectedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSubmittedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSupportingDocumentUploadedAt;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApplicationAwaitingInformation;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApprovedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anAssessedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.PdfFiles.aPdf;
import static be.achzak.civicgrant.core.grantapplication.domain.ProjectProposalBuilder.aProjectProposal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.common.domain.error.ConflictException;
import be.achzak.civicgrant.core.common.domain.error.NotFoundException;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("Grant application lifecycle")
class GrantApplicationLifecycleTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");
    private static final FundingCall CALL = aFundingCall().build();
    private static final SupportingDocument DOCUMENT =
            aSupportingDocumentUploadedAt(INFORMATION_REQUESTED_AT.plusSeconds(60));

    enum Action {
        EDIT(
                Set.of(ApplicationStatus.DRAFT),
                application -> application.edit(aProjectProposal().build(), CALL, anApplicant(), NOW)),
        ATTACH_DOCUMENT(
                Set.of(ApplicationStatus.DRAFT, ApplicationStatus.INFORMATION_REQUESTED),
                application -> application.attachDocument(
                        "offerte.pdf", SupportingDocument.CONTENT_TYPE, aPdf(), CALL, anApplicant(), NOW)),
        REMOVE_DOCUMENT(
                Set.of(ApplicationStatus.DRAFT, ApplicationStatus.INFORMATION_REQUESTED),
                application -> application.removeDocument(DOCUMENT.id(), anApplicant(), NOW)),
        SUBMIT(
                Set.of(ApplicationStatus.DRAFT),
                ApplicationStatus.SUBMITTED,
                application -> application.submit(CALL, anApplicant(), NOW)),
        REQUEST_INFORMATION(
                Set.of(ApplicationStatus.SUBMITTED),
                ApplicationStatus.INFORMATION_REQUESTED,
                application -> application.requestInformation(
                        "Waar zijn de statuten van de vzw?", NOW.plus(Duration.ofDays(14)), anAssessor(), NOW)),
        REPLY(
                Set.of(ApplicationStatus.INFORMATION_REQUESTED),
                ApplicationStatus.SUBMITTED,
                application -> application.replyToInformationRequest("De statuten zitten erbij.", anApplicant(), NOW)),
        RECORD_ASSESSMENT(
                Set.of(ApplicationStatus.SUBMITTED, ApplicationStatus.INFORMATION_REQUESTED),
                ApplicationStatus.ASSESSED,
                application -> application.recordAssessment(
                        CALL,
                        ConditionChecks.allMet(CALL.conditions()),
                        new Recommendation.Approve(euros("8000.00")),
                        "Sterk buurtproject.",
                        anAssessor(),
                        NOW)),
        APPROVE(
                Set.of(ApplicationStatus.ASSESSED),
                ApplicationStatus.APPROVED,
                application -> application.approve(euros("8000.00"), "Goed onderbouwd.", aDecisionMaker(), NOW)),
        REJECT(
                Set.of(ApplicationStatus.ASSESSED),
                ApplicationStatus.REJECTED,
                application ->
                        application.reject(RejectionGround.INCOMPLETE, "Onvolledig dossier.", aDecisionMaker(), NOW));

        private final Set<ApplicationStatus> from;
        private final ApplicationStatus to;
        private final Consumer<GrantApplication> perform;

        Action(Set<ApplicationStatus> from, Consumer<GrantApplication> perform) {
            this(from, null, perform);
        }

        Action(Set<ApplicationStatus> from, ApplicationStatus to, Consumer<GrantApplication> perform) {
            this.from = from;
            this.to = to;
            this.perform = perform;
        }

        private ApplicationStatus statusAfter(ApplicationStatus before) {
            return to == null ? before : to;
        }
    }

    private static GrantApplication inStatus(ApplicationStatus status) {
        GrantApplicationBuilder builder = switch (status) {
            case DRAFT -> aDraftApplication();
            case SUBMITTED -> aSubmittedApplication();
            case INFORMATION_REQUESTED -> anApplicationAwaitingInformation();
            case ASSESSED -> anAssessedApplication();
            case APPROVED -> anApprovedApplication();
            case REJECTED -> aRejectedApplication();
        };
        return builder.forCall(CALL).withDocuments(DOCUMENT).build();
    }

    static Stream<Arguments> allowedTransitions() {
        return Arrays.stream(Action.values())
                .flatMap(action -> action.from.stream().map(status -> Arguments.of(action, status)));
    }

    static Stream<Arguments> forbiddenTransitions() {
        return Arrays.stream(Action.values())
                .flatMap(action -> Arrays.stream(ApplicationStatus.values())
                        .filter(status -> !action.from.contains(status))
                        .map(status -> Arguments.of(action, status)));
    }

    @ParameterizedTest(name = "{0} on a {1} application")
    @MethodSource("allowedTransitions")
    @DisplayName("allows each action in its own statuses, moving to the next one or staying")
    void allowsEachActionInItsOwnStatuses(Action action, ApplicationStatus status) {
        // given
        GrantApplication application = inStatus(status);

        // when
        action.perform.accept(application);

        // then
        assertThat(application.status()).isEqualTo(action.statusAfter(status));
        assertThat(application.pullEvents()).hasSize(1);
    }

    @ParameterizedTest(name = "{0} on a {1} application")
    @MethodSource("forbiddenTransitions")
    @DisplayName("refuses each action in any other status, changing nothing")
    void refusesEachActionInAnyOtherStatus(Action action, ApplicationStatus status) {
        // given
        GrantApplication application = inStatus(status);

        // when
        Throwable thrown = catchThrowable(() -> action.perform.accept(application));

        // then
        assertThat(thrown).isInstanceOfAny(ConflictException.class, NotFoundException.class);
        assertThat(application.status()).isEqualTo(status);
        assertThat(application.pullEvents()).isEmpty();
    }
}
