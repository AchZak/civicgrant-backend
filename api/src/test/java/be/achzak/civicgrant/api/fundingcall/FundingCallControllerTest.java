package be.achzak.civicgrant.api.fundingcall;

import static be.achzak.civicgrant.api.security.AccessTokens.accessToken;
import static be.achzak.civicgrant.api.security.AccessTokens.actor;
import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import be.achzak.civicgrant.api.security.ApiWebMvcTest;
import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.GetFundingCallQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.GetFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.OpenFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.OpenFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.domain.BudgetEnvelope;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallAnnouncement;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@ApiWebMvcTest(FundingCallController.class)
@DisplayName("Funding call endpoints")
class FundingCallControllerTest {

    private static final Instant CLOSES_AT = Instant.parse("2026-06-30T22:00:00Z");

    @Autowired
    private MockMvcTester mvc;

    @MockitoBean
    private ListFundingCallsUseCase listFundingCalls;

    @MockitoBean
    private GetFundingCallUseCase getFundingCall;

    @MockitoBean
    private OpenFundingCallUseCase openFundingCall;

    @MockitoBean
    private CorrectFundingCallUseCase correctFundingCall;

    @Nested
    @DisplayName("Opening a funding call")
    class Opening {

        private static final Instant NEW_CALL_OPENS_AT = Instant.parse("2026-12-01T08:00:00Z");
        private static final Instant NEW_CALL_CLOSES_AT = Instant.parse("2027-03-31T22:00:00Z");

        private final OpenFundingCallCommand command = new OpenFundingCallCommand(
                new FundingCallReference("GRN-2027"),
                new LocalizedText("Groene daken 2027", "Toitures vertes 2027"),
                new LocalizedText(
                        "Groene daken op verenigingsgebouwen.", "Des toitures vertes sur les locaux associatifs."),
                List.of(new LocalizedText("Het gebouw staat in Brussel.", "Le bâtiment se trouve à Bruxelles.")),
                new SubmissionPeriod(NEW_CALL_OPENS_AT, NEW_CALL_CLOSES_AT),
                euros("80000.00"),
                euros("20000.00"),
                actor(Role.PROGRAMME_MANAGER));

        @Test
        @DisplayName("opens a call and answers 201 with its location and the stored call")
        void opensACallAndAnswers201WithItsLocationAndTheStoredCall() {
            // given
            FundingCall opened = FundingCall.restore(
                    FundingCallId.generate(),
                    new FundingCallReference("GRN-2027"),
                    FundingCallAnnouncement.of(command.title(), command.purpose(), command.conditions()),
                    command.submissionPeriod(),
                    BudgetEnvelope.unspent(euros("80000.00"), euros("20000.00")),
                    0,
                    Instant.parse("2026-11-21T10:00:00Z"));
            given(openFundingCall.open(command)).willReturn(opened.id());
            given(getFundingCall.get(new GetFundingCallQuery(opened.id(), actor(Role.PROGRAMME_MANAGER))))
                    .willReturn(opened);

            // when
            MvcTestResult result = open("GRN-2027", NEW_CALL_CLOSES_AT);

            // then
            assertThat(result).hasStatus(HttpStatus.CREATED);
            assertThat(result)
                    .headers()
                    .hasValue(
                            "Location",
                            "http://localhost/api/v1/fundingCalls/"
                                    + opened.id().value());
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.reference")
                    .asString()
                    .isEqualTo("GRN-2027");
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.remainingBudget")
                    .asNumber()
                    .satisfies(amount ->
                            assertThat(new BigDecimal(amount.toString())).isEqualByComparingTo("80000"));
        }

        @Test
        @DisplayName("returns 400 submissionPeriodClosesBeforeOpening without calling the use case")
        void returns400WhenTheCallClosesBeforeItOpens() {
            // when
            MvcTestResult result = open("GRN-2027", NEW_CALL_OPENS_AT.minusSeconds(1));

            // then
            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.type")
                    .asString()
                    .isEqualTo("urn:problem-type:civicgrant:submissionPeriodClosesBeforeOpening");
            then(openFundingCall).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("returns 400 badRequest for a reference in lower case, which the contract refuses")
        void returns400BadRequestForAReferenceInLowerCase() {
            // when
            MvcTestResult result = open("grn-2027", NEW_CALL_CLOSES_AT);

            // then
            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.type")
                    .asString()
                    .isEqualTo("urn:problem-type:belgif:badRequest");
            then(openFundingCall).shouldHaveNoInteractions();
        }

        @Test
        @DisplayName("returns 400 fundingCallReferenceInvalid for a double hyphen, without calling the use case")
        void returns400ForAReferenceWithADoubleHyphen() {
            // when
            MvcTestResult result = open("GRN--2027", NEW_CALL_CLOSES_AT);

            // then
            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.type")
                    .asString()
                    .isEqualTo("urn:problem-type:civicgrant:fundingCallReferenceInvalid");
            then(openFundingCall).shouldHaveNoInteractions();
        }

        private MvcTestResult open(String reference, Instant closesAt) {
            return mvc.post()
                    .uri("/api/v1/fundingCalls")
                    .with(accessToken(Role.PROGRAMME_MANAGER))
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("""
                            {
                              "reference": "%s",
                              "title": {"nl": "Groene daken 2027", "fr": "Toitures vertes 2027"},
                              "purpose": {"nl": "Groene daken op verenigingsgebouwen.", "fr": "Des toitures vertes sur les locaux associatifs."},
                              "conditions": [{"nl": "Het gebouw staat in Brussel.", "fr": "Le bâtiment se trouve à Bruxelles."}],
                              "opensAt": "%s",
                              "closesAt": "%s",
                              "totalBudget": 80000.00,
                              "maxAmountPerApplication": 20000.00
                            }
                            """.formatted(reference, NEW_CALL_OPENS_AT, closesAt))
                    .exchange();
        }
    }

    @Test
    @DisplayName("corrects a call and answers 200 with the call read back")
    void correctsACallAndAnswers200WithTheCallReadBack() {
        // given
        FundingCall corrected = fundingCall();
        given(getFundingCall.get(new GetFundingCallQuery(corrected.id(), actor(Role.PROGRAMME_MANAGER))))
                .willReturn(corrected);

        // when
        MvcTestResult result = mvc.put()
                .uri("/api/v1/fundingCalls/{fundingCallId}", corrected.id().value())
                .with(accessToken(Role.PROGRAMME_MANAGER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {
                          "title": {"nl": "Buurtprojecten 2026", "fr": "Projets de quartier 2026"},
                          "purpose": {"nl": "Voor de buurt.", "fr": "Pour le quartier."},
                          "conditions": [{"nl": "In Brussel.", "fr": "Dans la capitale."}],
                          "opensAt": "2026-03-01T08:00:00Z",
                          "closesAt": "2026-06-30T22:00:00Z",
                          "totalBudget": 50000.00,
                          "maxAmountPerApplication": 15000.00
                        }
                        """)
                .exchange();

        // then
        then(correctFundingCall)
                .should()
                .correct(new CorrectFundingCallCommand(
                        corrected.id(),
                        new LocalizedText("Buurtprojecten 2026", "Projets de quartier 2026"),
                        new LocalizedText("Voor de buurt.", "Pour le quartier."),
                        List.of(new LocalizedText("In Brussel.", "Dans la capitale.")),
                        corrected.submissionPeriod(),
                        euros("50000.00"),
                        euros("15000.00"),
                        actor(Role.PROGRAMME_MANAGER)));
        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.reference").asString().isEqualTo("NBH-2026");
    }

    @Nested
    @DisplayName("Listing funding calls")
    class Listing {

        @Test
        @DisplayName("returns the open funding calls with their dates and budgets when no status is given")
        void returnsTheOpenFundingCallsWhenNoStatusIsGiven() {
            // given
            FundingCall fundingCall = fundingCall();
            given(listFundingCalls.list(new ListFundingCallsQuery(FundingCallStatus.OPEN, actor(Role.APPLICANT))))
                    .willReturn(List.of(fundingCall));

            // when
            MvcTestResult result = mvc.get()
                    .uri("/api/v1/fundingCalls")
                    .with(accessToken(Role.APPLICANT))
                    .exchange();

            // then
            assertThat(result).hasStatusOk();
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].id")
                    .asString()
                    .isEqualTo(fundingCall.id().value().toString());
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].reference")
                    .asString()
                    .isEqualTo("NBH-2026");
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].title.fr")
                    .asString()
                    .isEqualTo("Projets de quartier 2026");
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].closesAt")
                    .asString()
                    .satisfies(closesAt -> assertThat(
                                    OffsetDateTime.parse(closesAt).toInstant())
                            .isEqualTo(CLOSES_AT));
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].maxAmountPerApplication")
                    .asNumber()
                    .satisfies(amount ->
                            assertThat(new BigDecimal(amount.toString())).isEqualByComparingTo("15000"));
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].totalBudget")
                    .asNumber()
                    .satisfies(amount ->
                            assertThat(new BigDecimal(amount.toString())).isEqualByComparingTo("50000"));
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].committedBudget")
                    .asNumber()
                    .satisfies(amount ->
                            assertThat(new BigDecimal(amount.toString())).isEqualByComparingTo("12500"));
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].remainingBudget")
                    .asNumber()
                    .satisfies(amount ->
                            assertThat(new BigDecimal(amount.toString())).isEqualByComparingTo("37500"));
        }

        @Test
        @DisplayName("returns the funding calls in the status asked for")
        void returnsTheFundingCallsInTheStatusAskedFor() {
            // given
            FundingCall fundingCall = fundingCall();
            given(listFundingCalls.list(
                            new ListFundingCallsQuery(FundingCallStatus.CLOSED, actor(Role.PROGRAMME_MANAGER))))
                    .willReturn(List.of(fundingCall));

            // when
            MvcTestResult result = mvc.get()
                    .uri("/api/v1/fundingCalls?status=CLOSED")
                    .with(accessToken(Role.PROGRAMME_MANAGER))
                    .exchange();

            // then
            assertThat(result).hasStatusOk();
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.items[0].id")
                    .asString()
                    .isEqualTo(fundingCall.id().value().toString());
        }

        @Test
        @DisplayName("returns an empty item list when no funding call is in that status")
        void returnsAnEmptyItemListWhenNoFundingCallIsInThatStatus() {
            // given
            given(listFundingCalls.list(new ListFundingCallsQuery(FundingCallStatus.UPCOMING, actor(Role.ASSESSOR))))
                    .willReturn(List.of());

            // when
            MvcTestResult result = mvc.get()
                    .uri("/api/v1/fundingCalls?status=UPCOMING")
                    .with(accessToken(Role.ASSESSOR))
                    .exchange();

            // then
            assertThat(result).hasStatusOk();
            assertThat(result).bodyJson().isLenientlyEqualTo("{\"items\": []}");
        }

        @Test
        @DisplayName("returns 400 badRequest for a status the contract doesn't know, without calling the use case")
        void returns400BadRequestForAnUnknownStatus() {
            // when
            MvcTestResult result = mvc.get()
                    .uri("/api/v1/fundingCalls?status=ARCHIVED")
                    .with(accessToken(Role.APPLICANT))
                    .exchange();

            // then
            assertThat(result).hasStatus(HttpStatus.BAD_REQUEST);
            assertThat(result)
                    .bodyJson()
                    .extractingPath("$.type")
                    .asString()
                    .isEqualTo("urn:problem-type:belgif:badRequest");
            then(listFundingCalls).shouldHaveNoInteractions();
        }
    }

    @Test
    @DisplayName("returns a funding call by its id")
    void returnsAFundingCallByItsId() {
        // given
        FundingCall fundingCall = fundingCall();
        given(getFundingCall.get(new GetFundingCallQuery(fundingCall.id(), actor(Role.APPLICANT))))
                .willReturn(fundingCall);

        // when
        MvcTestResult result = mvc.get()
                .uri("/api/v1/fundingCalls/{fundingCallId}", fundingCall.id().value())
                .with(accessToken(Role.APPLICANT))
                .exchange();

        // then
        assertThat(result).hasStatusOk();
        assertThat(result).bodyJson().extractingPath("$.reference").asString().isEqualTo("NBH-2026");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.purpose.nl")
                .asString()
                .isEqualTo("Projecten die buren samenbrengen.");
        assertThat(result)
                .bodyJson()
                .extractingPath("$.conditions[0].id")
                .asString()
                .isEqualTo(fundingCall.conditions().getFirst().id().value().toString());
        assertThat(result)
                .bodyJson()
                .extractingPath("$.conditions[0].text.fr")
                .asString()
                .isEqualTo("Le projet se déroule à Bruxelles.");
    }

    private static FundingCall fundingCall() {
        return FundingCall.restore(
                FundingCallId.generate(),
                new FundingCallReference("NBH-2026"),
                FundingCallAnnouncement.of(
                        new LocalizedText("Buurtprojecten 2026", "Projets de quartier 2026"),
                        new LocalizedText(
                                "Projecten die buren samenbrengen.", "Des projets qui rapprochent les voisins."),
                        List.of(new LocalizedText(
                                "Het project vindt plaats in Brussel.", "Le projet se déroule à Bruxelles."))),
                new SubmissionPeriod(Instant.parse("2026-03-01T08:00:00Z"), CLOSES_AT),
                new BudgetEnvelope(euros("50000.00"), euros("12500.00"), euros("15000.00")),
                0,
                Instant.parse("2026-01-10T09:00:00Z"));
    }
}
