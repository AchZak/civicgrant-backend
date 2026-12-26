package be.achzak.civicgrant.core.grantapplication.domain;

import static be.achzak.civicgrant.core.common.domain.error.DomainExceptionAssert.assertThatDomainException;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anAssessor;
import static be.achzak.civicgrant.core.common.domain.identity.Actors.anotherApplicant;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.CLOSES_AT;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.aFundingCall;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.INFORMATION_REQUESTED_AT;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.SUBMITTED_AT;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aDraftApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSubmittedApplication;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSupportingDocument;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.aSupportingDocumentUploadedAt;
import static be.achzak.civicgrant.core.grantapplication.domain.GrantApplicationBuilder.anApplicationAwaitingInformation;
import static be.achzak.civicgrant.core.grantapplication.domain.PdfFiles.aPdf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.grantapplication.domain.event.DocumentAttached;
import be.achzak.civicgrant.core.grantapplication.domain.event.DocumentRemoved;
import java.time.Instant;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

@DisplayName("Supporting documents of a grant application")
class GrantApplicationDocumentsTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");

    private final FundingCall call = aFundingCall().build();

    private static SupportingDocument[] supportingDocumentsUploadedAt(int count, Instant uploadedAt) {
        return Stream.generate(() -> aSupportingDocumentUploadedAt(uploadedAt))
                .limit(count)
                .toArray(SupportingDocument[]::new);
    }

    @Nested
    @DisplayName("Attaching and removing a document")
    class SupportingDocuments {

        private static final String PDF = "application/pdf";

        @Test
        @DisplayName("attaches a document to a draft")
        void attachesDocumentToDraft() {
            // given
            GrantApplication application =
                    aDraftApplication().forCall(call).withoutDocuments().build();

            // when
            SupportingDocument document =
                    application.attachDocument("begroting.pdf", PDF, aPdf(), call, anApplicant(), NOW);

            // then
            assertThat(application.documents()).containsExactly(document);
            assertThat(document.fileName()).isEqualTo("begroting.pdf");
            assertThat(document.uploadedBy()).isEqualTo(anApplicant().id());
            assertThat(document.uploadedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("records DocumentAttached")
        void recordsDocumentAttached() {
            // given
            GrantApplication application =
                    aDraftApplication().forCall(call).withoutDocuments().build();

            // when
            SupportingDocument document =
                    application.attachDocument("begroting.pdf", PDF, aPdf(), call, anApplicant(), NOW);

            // then
            assertThat(application.pullEvents())
                    .containsExactly(new DocumentAttached(
                            application.id(), document.id(), anApplicant().id(), NOW));
        }

        @Test
        @DisplayName("leaves the draft unchanged when the document is refused")
        void leavesTheDraftUnchangedWhenTheDocumentIsRefused() {
            // given
            GrantApplication application =
                    aDraftApplication().forCall(call).withoutDocuments().build();

            // when
            Throwable thrown = catchThrowable(
                    () -> application.attachDocument("foto.png", "image/png", aPdf(), call, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("DOCUMENT_NOT_PDF");
            assertThat(application.documents()).isEmpty();
            assertThat(application.pullEvents()).isEmpty();
        }

        @Test
        @DisplayName("rejects a document for a submitted application")
        void rejectsDocumentForSubmittedApplication() {
            // given
            GrantApplication application = aSubmittedApplication().forCall(call).build();

            // when
            Throwable thrown = catchThrowable(
                    () -> application.attachDocument("begroting.pdf", PDF, aPdf(), call, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("APPLICATION_NOT_DRAFT");
        }

        @Test
        @DisplayName("rejects a new document once the call has closed")
        void rejectsNewDocumentOnceTheCallHasClosed() {
            // given
            GrantApplication application = aDraftApplication().forCall(call).build();

            // when
            Throwable thrown = catchThrowable(
                    () -> application.attachDocument("begroting.pdf", PDF, aPdf(), call, anApplicant(), CLOSES_AT));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("FUNDING_CALL_CLOSED");
        }

        @Test
        @DisplayName("accepts a tenth document")
        void acceptsATenthDocument() {
            // given
            GrantApplication application = aDraftApplication()
                    .forCall(call)
                    .withDocuments(supportingDocumentsUploadedAt(9, NOW))
                    .build();

            // when
            application.attachDocument("offerte.pdf", PDF, aPdf(), call, anApplicant(), NOW);

            // then
            assertThat(application.documents()).hasSize(10);
        }

        @Test
        @DisplayName("rejects an eleventh document")
        void rejectsAnEleventhDocument() {
            // given
            GrantApplication application = aDraftApplication()
                    .forCall(call)
                    .withDocuments(supportingDocumentsUploadedAt(10, NOW))
                    .build();

            // when
            Throwable thrown = catchThrowable(
                    () -> application.attachDocument("begroting.pdf", PDF, aPdf(), call, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("TOO_MANY_DOCUMENTS");
            assertThat(application.documents()).hasSize(10);
        }

        @Test
        @DisplayName("rejects a second document with the same name, whatever its capitals")
        void rejectsASecondDocumentWithTheSameNameWhateverItsCapitals() {
            // given
            SupportingDocument attached = aSupportingDocument();
            GrantApplication application =
                    aDraftApplication().forCall(call).withDocuments(attached).build();

            // when
            Throwable thrown = catchThrowable(
                    () -> application.attachDocument("Begroting.PDF", PDF, aPdf(), call, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("DOCUMENT_ALREADY_ATTACHED");
            assertThat(application.documents()).containsExactly(attached);
        }

        @Test
        @DisplayName("removes a document from a draft")
        void removesDocumentFromDraft() {
            // given
            SupportingDocument document = aSupportingDocument();
            GrantApplication application =
                    aDraftApplication().withDocuments(document).build();

            // when
            application.removeDocument(document.id(), anApplicant(), NOW);

            // then
            assertThat(application.documents()).isEmpty();
            assertThat(application.updatedAt()).isEqualTo(NOW);
        }

        @Test
        @DisplayName("records DocumentRemoved")
        void recordsDocumentRemoved() {
            // given
            SupportingDocument document = aSupportingDocument();
            GrantApplication application =
                    aDraftApplication().withDocuments(document).build();

            // when
            application.removeDocument(document.id(), anApplicant(), NOW);

            // then
            assertThat(application.pullEvents())
                    .containsExactly(new DocumentRemoved(
                            application.id(), document.id(), anApplicant().id(), NOW));
        }

        @Test
        @DisplayName("answers not found for a document the draft doesn't have")
        void answersNotFoundForUnknownDocument() {
            // given
            GrantApplication application = aDraftApplication().build();

            // when
            Throwable thrown =
                    catchThrowable(() -> application.removeDocument(DocumentId.generate(), anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isNotFound().hasCode("DOCUMENT_NOT_FOUND");
        }

        @Test
        @DisplayName("keeps the documents of a submitted application")
        void keepsTheDocumentsOfSubmittedApplication() {
            // given
            SupportingDocument document = aSupportingDocument();
            GrantApplication application =
                    aSubmittedApplication().withDocuments(document).build();

            // when
            Throwable thrown = catchThrowable(() -> application.removeDocument(document.id(), anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("APPLICATION_NOT_DRAFT");
            assertThat(application.documents()).containsExactly(document);
        }
    }

    @Nested
    @DisplayName("Completing an application the assessor asked about")
    class CompletingTheApplication {

        @Test
        @DisplayName("attaches a document, even once the call has closed")
        void attachesADocumentEvenOnceTheCallHasClosed() {
            // given
            GrantApplication application = anApplicationAwaitingInformation()
                    .forCall(call)
                    .withoutDocuments()
                    .build();

            // when
            SupportingDocument document = application.attachDocument(
                    "statuten.pdf", "application/pdf", aPdf(), call, anApplicant(), CLOSES_AT);

            // then
            assertThat(application.documents()).containsExactly(document);
        }

        @Test
        @DisplayName("attaches a document next to ten submitted ones")
        void attachesADocumentNextToTenSubmittedOnes() {
            // given
            GrantApplication application = anApplicationAwaitingInformation()
                    .forCall(call)
                    .withDocuments(supportingDocumentsUploadedAt(10, SUBMITTED_AT))
                    .build();

            // when
            application.attachDocument("statuten.pdf", "application/pdf", aPdf(), call, anApplicant(), NOW);

            // then
            assertThat(application.documents()).hasSize(11);
        }

        @Test
        @DisplayName("attaches a corrected version under the name of a submitted document")
        void attachesACorrectedVersionUnderTheNameOfASubmittedDocument() {
            // given
            SupportingDocument submitted = aSupportingDocumentUploadedAt(SUBMITTED_AT);
            GrantApplication application = anApplicationAwaitingInformation()
                    .forCall(call)
                    .withDocuments(submitted)
                    .build();

            // when
            SupportingDocument corrected = application.attachDocument(
                    submitted.fileName(), "application/pdf", aPdf(), call, anApplicant(), NOW);

            // then
            assertThat(application.documents()).containsExactly(submitted, corrected);
        }

        @Test
        @DisplayName("rejects an eleventh document added since the question")
        void rejectsAnEleventhDocumentAddedSinceTheQuestion() {
            // given
            GrantApplication application = anApplicationAwaitingInformation()
                    .forCall(call)
                    .withDocuments(supportingDocumentsUploadedAt(10, INFORMATION_REQUESTED_AT.plusSeconds(60)))
                    .build();

            // when
            Throwable thrown = catchThrowable(() ->
                    application.attachDocument("statuten.pdf", "application/pdf", aPdf(), call, anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isBusinessRuleViolation().hasCode("TOO_MANY_DOCUMENTS");
        }

        @Test
        @DisplayName("removes a document added since the question")
        void removesADocumentAddedSinceTheQuestion() {
            // given
            SupportingDocument added = aSupportingDocumentUploadedAt(INFORMATION_REQUESTED_AT.plusSeconds(60));
            GrantApplication application =
                    anApplicationAwaitingInformation().withDocuments(added).build();

            // when
            application.removeDocument(added.id(), anApplicant(), NOW);

            // then
            assertThat(application.documents()).isEmpty();
        }

        @Test
        @DisplayName("keeps the documents that were submitted")
        void keepsTheDocumentsThatWereSubmitted() {
            // given
            SupportingDocument submitted = aSupportingDocumentUploadedAt(SUBMITTED_AT);
            GrantApplication application =
                    anApplicationAwaitingInformation().withDocuments(submitted).build();

            // when
            Throwable thrown = catchThrowable(() -> application.removeDocument(submitted.id(), anApplicant(), NOW));

            // then
            assertThatDomainException(thrown).isConflict().hasCode("DOCUMENT_ALREADY_SUBMITTED");
            assertThat(application.documents()).containsExactly(submitted);
        }
    }

    @Nested
    @DisplayName("Reading a document")
    class ReadDocument {

        private final SupportingDocument document = aSupportingDocument();

        @Test
        @DisplayName("gives the applicant a document of their own draft")
        void givesTheApplicantADocumentOfTheirOwnDraft() {
            // given
            GrantApplication application =
                    aDraftApplication().withDocuments(document).build();

            // when
            SupportingDocument read = application.document(document.id(), anApplicant());

            // then
            assertThat(read).isEqualTo(document);
        }

        @Test
        @DisplayName("gives staff a document of a submitted application")
        void givesStaffADocumentOfASubmittedApplication() {
            // given
            GrantApplication application =
                    aSubmittedApplication().withDocuments(document).build();

            // when
            SupportingDocument read = application.document(document.id(), anAssessor());

            // then
            assertThat(read).isEqualTo(document);
        }

        @Test
        @DisplayName("hides the documents of a draft from staff, as if it didn't exist")
        void hidesTheDocumentsOfADraftFromStaff() {
            // given
            GrantApplication application =
                    aDraftApplication().withDocuments(document).build();

            // when
            Throwable thrown = catchThrowable(() -> application.document(document.id(), anAssessor()));

            // then
            assertThatDomainException(thrown).isNotFound().hasCode("APPLICATION_NOT_FOUND");
        }

        @Test
        @DisplayName("hides the documents from another applicant, as if the application didn't exist")
        void hidesTheDocumentsFromAnotherApplicant() {
            // given
            GrantApplication application =
                    aSubmittedApplication().withDocuments(document).build();

            // when
            Throwable thrown = catchThrowable(() -> application.document(document.id(), anotherApplicant()));

            // then
            assertThatDomainException(thrown).isNotFound().hasCode("APPLICATION_NOT_FOUND");
        }

        @Test
        @DisplayName("answers not found for a document the application doesn't have")
        void answersNotFoundForADocumentTheApplicationDoesNotHave() {
            // given
            GrantApplication application =
                    aDraftApplication().withDocuments(document).build();

            // when
            Throwable thrown = catchThrowable(() -> application.document(DocumentId.generate(), anApplicant()));

            // then
            assertThatDomainException(thrown).isNotFound().hasCode("DOCUMENT_NOT_FOUND");
        }
    }
}
