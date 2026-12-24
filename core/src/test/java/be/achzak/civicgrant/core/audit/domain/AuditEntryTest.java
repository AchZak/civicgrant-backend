package be.achzak.civicgrant.core.audit.domain;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.aDecisionMaker;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.aProgrammeManager;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallCorrected;
import be.achzak.civicgrant.core.fundingcall.domain.event.FundingCallLaunched;
import be.achzak.civicgrant.core.fundingcall.domain.event.GrantCommitted;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import be.achzak.civicgrant.core.grantapplication.domain.DocumentId;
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
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationProvided;
import be.achzak.civicgrant.core.grantapplication.domain.event.InformationRequested;
import be.achzak.civicgrant.core.organisation.domain.EnterpriseNumber;
import be.achzak.civicgrant.core.organisation.domain.OrganisationId;
import be.achzak.civicgrant.core.organisation.domain.event.OrganisationRegistered;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Audit entry")
class AuditEntryTest {

    private static final ApplicationId APPLICATION =
            new ApplicationId(UUID.fromString("0f6e1d1c-0001-4000-8000-000000000001"));
    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");

    @Test
    @DisplayName("keeps the application as its subject, the actor and the moment of the event")
    void keepsTheApplicationAsItsSubjectTheActorAndTheMoment() {
        // given
        ApplicationSubmitted submitted = new ApplicationSubmitted(
                APPLICATION, euros("8000.00"), anApplicant().id(), NOW);

        // when
        AuditEntry entry = AuditEntry.from(submitted);

        // then
        assertThat(entry.subject()).isEqualTo(new AuditSubject.Application(APPLICATION));
        assertThat(entry.actorId()).isEqualTo(anApplicant().id());
        assertThat(entry.occurredAt()).isEqualTo(NOW);
    }

    @Test
    @DisplayName("records a registration on the organisation, with its enterprise number")
    void recordsRegistrationOnTheOrganisation() {
        // given
        OrganisationId organisation = new OrganisationId(UUID.fromString("0f6e1d1c-0003-4000-8000-000000000003"));
        OrganisationRegistered registered = new OrganisationRegistered(
                organisation, new EnterpriseNumber("0202239951"), anApplicant().id(), NOW);

        // when
        AuditEntry entry = AuditEntry.from(registered);

        // then
        assertThat(entry.subject()).isEqualTo(new AuditSubject.Organisation(organisation));
        assertThat(entry.action()).isEqualTo(AuditAction.ORGANISATION_REGISTERED);
        assertThat(entry.details()).isEqualTo(Map.of("enterpriseNumber", "0202239951"));
    }

    @Test
    @DisplayName("records a creation with its funding call and organisation")
    void recordsCreation() {
        // given
        FundingCallId call = new FundingCallId(UUID.fromString("0f6e1d1c-0002-4000-8000-000000000002"));
        OrganisationId organisation = new OrganisationId(UUID.fromString("0f6e1d1c-0003-4000-8000-000000000003"));

        // when
        AuditEntry entry = AuditEntry.from(new ApplicationCreated(
                APPLICATION, call, organisation, anApplicant().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.APPLICATION_CREATED);
        assertThat(entry.details())
                .isEqualTo(Map.of(
                        "fundingCallId", "0f6e1d1c-0002-4000-8000-000000000002",
                        "organisationId", "0f6e1d1c-0003-4000-8000-000000000003"));
    }

    @Test
    @DisplayName("records an edit with the new requested amount")
    void recordsEdit() {
        // when
        AuditEntry entry = AuditEntry.from(new ApplicationEdited(
                APPLICATION, euros("9000.00"), anApplicant().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.APPLICATION_EDITED);
        assertThat(entry.details()).isEqualTo(Map.of("requestedAmount", "9000.00"));
    }

    @Test
    @DisplayName("records an attached document by its id only")
    void recordsAttachedDocument() {
        // given
        DocumentId document = new DocumentId(UUID.fromString("0f6e1d1c-0004-4000-8000-000000000004"));

        // when
        AuditEntry entry = AuditEntry.from(
                new DocumentAttached(APPLICATION, document, anApplicant().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.DOCUMENT_ATTACHED);
        assertThat(entry.details()).isEqualTo(Map.of("documentId", "0f6e1d1c-0004-4000-8000-000000000004"));
    }

    @Test
    @DisplayName("records a removed document by its id only")
    void recordsRemovedDocument() {
        // given
        DocumentId document = new DocumentId(UUID.fromString("0f6e1d1c-0004-4000-8000-000000000004"));

        // when
        AuditEntry entry = AuditEntry.from(
                new DocumentRemoved(APPLICATION, document, anApplicant().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.DOCUMENT_REMOVED);
        assertThat(entry.details()).isEqualTo(Map.of("documentId", "0f6e1d1c-0004-4000-8000-000000000004"));
    }

    @Test
    @DisplayName("records a submission with the requested amount")
    void recordsSubmission() {
        // when
        AuditEntry entry = AuditEntry.from(new ApplicationSubmitted(
                APPLICATION, euros("8000.00"), anApplicant().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.APPLICATION_SUBMITTED);
        assertThat(entry.details()).isEqualTo(Map.of("requestedAmount", "8000.00"));
    }

    @Test
    @DisplayName("records a request for information with its reply date, not the question")
    void recordsARequestForInformation() {
        // when
        AuditEntry entry = AuditEntry.from(new InformationRequested(
                APPLICATION, Instant.parse("2026-04-29T22:00:00Z"), anAssessor().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.INFORMATION_REQUESTED);
        assertThat(entry.details()).isEqualTo(Map.of("replyBy", "2026-04-29T22:00:00Z"));
    }

    @Test
    @DisplayName("records a reply without its text")
    void recordsAReplyWithoutItsText() {
        // when
        AuditEntry entry = AuditEntry.from(
                new InformationProvided(APPLICATION, anApplicant().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.INFORMATION_PROVIDED);
        assertThat(entry.details()).isEmpty();
    }

    @Test
    @DisplayName("records an approval recommendation with the proposed amount")
    void recordsApprovalRecommendation() {
        // given
        Recommendation approve = new Recommendation.Approve(euros("7500.00"));

        // when
        AuditEntry entry = AuditEntry.from(
                new AssessmentRecorded(APPLICATION, true, approve, anAssessor().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.ASSESSMENT_RECORDED);
        assertThat(entry.details())
                .isEqualTo(Map.of("eligible", "true", "recommendation", "APPROVE", "proposedAmount", "7500.00"));
    }

    @Test
    @DisplayName("records a rejection recommendation without an amount")
    void recordsRejectionRecommendation() {
        // given
        Recommendation reject = new Recommendation.Reject();

        // when
        AuditEntry entry = AuditEntry.from(
                new AssessmentRecorded(APPLICATION, false, reject, anAssessor().id(), NOW));

        // then
        assertThat(entry.details()).isEqualTo(Map.of("eligible", "false", "recommendation", "REJECT"));
    }

    @Test
    @DisplayName("records an approval with the granted amount, not the motivation")
    void recordsApproval() {
        // when
        AuditEntry entry = AuditEntry.from(new ApplicationApproved(
                APPLICATION, euros("7000.00"), aDecisionMaker().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.APPLICATION_APPROVED);
        assertThat(entry.details()).isEqualTo(Map.of("grantedAmount", "7000.00"));
    }

    @Test
    @DisplayName("records a rejection with its ground, not the motivation")
    void recordsRejection() {
        // when
        AuditEntry entry = AuditEntry.from(new ApplicationRejected(
                APPLICATION, RejectionGround.INELIGIBLE, aDecisionMaker().id(), NOW));

        // then
        assertThat(entry.action()).isEqualTo(AuditAction.APPLICATION_REJECTED);
        assertThat(entry.details()).isEqualTo(Map.of("rejectionGround", "INELIGIBLE"));
    }

    @Test
    @DisplayName("records a launch on the funding call, with its reference and total budget, not its titles")
    void recordsLaunchOnTheFundingCall() {
        // given
        FundingCallId call = new FundingCallId(UUID.fromString("0f6e1d1c-0002-4000-8000-000000000002"));

        // when
        Optional<AuditEntry> entry = AuditEntry.from(new FundingCallLaunched(
                call,
                new FundingCallReference("GRN-2027"),
                euros("80000.00"),
                aProgrammeManager().id(),
                NOW));

        // then
        assertThat(entry)
                .contains(new AuditEntry(
                        new AuditSubject.FundingCall(call),
                        AuditAction.FUNDING_CALL_LAUNCHED,
                        aProgrammeManager().id(),
                        NOW,
                        Map.of("reference", "GRN-2027", "totalBudget", "80000.00")));
    }

    @Test
    @DisplayName("records a correction with the call's total budget")
    void recordsACorrectionWithTheCallsTotalBudget() {
        // given
        FundingCallId call = new FundingCallId(UUID.fromString("0f6e1d1c-0002-4000-8000-000000000002"));

        // when
        Optional<AuditEntry> entry = AuditEntry.from(new FundingCallCorrected(
                call, euros("90000.00"), aProgrammeManager().id(), NOW));

        // then
        assertThat(entry)
                .contains(new AuditEntry(
                        new AuditSubject.FundingCall(call),
                        AuditAction.FUNDING_CALL_CORRECTED,
                        aProgrammeManager().id(),
                        NOW,
                        Map.of("totalBudget", "90000.00")));
    }

    @Test
    @DisplayName("records nothing for a committed grant, which the approval already records")
    void recordsNothingForACommittedGrant() {
        // given
        FundingCallId call = new FundingCallId(UUID.fromString("0f6e1d1c-0002-4000-8000-000000000002"));

        // when
        Optional<AuditEntry> entry = AuditEntry.from(
                new GrantCommitted(call, euros("7000.00"), aDecisionMaker().id(), NOW));

        // then
        assertThat(entry).isEmpty();
    }
}
