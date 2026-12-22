package be.achzak.civicgrant.persistence.fundingcall;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.junit.jupiter.api.Named.named;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.common.domain.error.ConflictException;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.common.domain.identity.UserId;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallRepository;
import be.achzak.civicgrant.core.fundingcall.domain.BudgetEnvelope;
import be.achzak.civicgrant.core.fundingcall.domain.EligibilityCondition;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallAnnouncement;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import be.achzak.civicgrant.persistence.PersistenceTest;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.jdbc.core.simple.JdbcClient;

@PersistenceTest
@DisplayName("Funding call persistence")
class FundingCallPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");

    @Autowired
    private FundingCallRepository fundingCalls;

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private JdbcClient jdbc;

    @Test
    @DisplayName("loads a funding call with every column")
    void loadsAFundingCallWithEveryColumn() {
        // given
        FundingCall stored = fundingCall("NBH-2026", NOW.minus(Duration.ofDays(30)), NOW.plus(Duration.ofDays(60)));
        insert(stored);

        // when
        Optional<FundingCall> loaded = fundingCalls.findById(stored.id());

        // then
        assertThat(loaded).get().usingRecursiveComparison().isEqualTo(stored);
    }

    @Test
    @DisplayName("finds nothing for an unknown id")
    void findsNothingForAnUnknownId() {
        // when
        Optional<FundingCall> loaded = fundingCalls.findById(FundingCallId.generate());

        // then
        assertThat(loaded).isEmpty();
    }

    @Nested
    @DisplayName("Finding calls by status")
    class FindingCallsByStatus {

        private final FundingCall openingNow = fundingCall("OPENING", NOW, NOW.plus(Duration.ofDays(10)));
        private final FundingCall closingNow = fundingCall("CLOSING", NOW.minus(Duration.ofDays(30)), NOW);
        private final FundingCall openingLater =
                fundingCall("UPCOMING", NOW.plusSeconds(1), NOW.plus(Duration.ofDays(30)));

        @Test
        @DisplayName("finds the calls that open after the moment as upcoming")
        void findsTheCallsThatOpenAfterTheMomentAsUpcoming() {
            // given
            insertAll();

            // when
            List<FundingCall> upcoming = fundingCalls.findWithStatusAt(FundingCallStatus.UPCOMING, NOW);

            // then
            assertThat(upcoming).extracting(FundingCall::id).containsExactly(openingLater.id());
        }

        @Test
        @DisplayName("finds the calls open from their opening instant until just before their closing one")
        void findsTheCallsOpenFromTheirOpeningInstantUntilJustBeforeTheirClosingOne() {
            // given
            insertAll();

            // when
            List<FundingCall> open = fundingCalls.findWithStatusAt(FundingCallStatus.OPEN, NOW);

            // then
            assertThat(open).extracting(FundingCall::id).containsExactly(openingNow.id());
        }

        @Test
        @DisplayName("finds the calls closed from their closing instant on")
        void findsTheCallsClosedFromTheirClosingInstantOn() {
            // given
            insertAll();

            // when
            List<FundingCall> closed = fundingCalls.findWithStatusAt(FundingCallStatus.CLOSED, NOW);

            // then
            assertThat(closed).extracting(FundingCall::id).containsExactly(closingNow.id());
        }

        private void insertAll() {
            insert(openingNow);
            insert(closingNow);
            insert(openingLater);
        }
    }

    @Nested
    @DisplayName("Saving the committed budget")
    class SavingTheCommittedBudget {

        private static final Actor DECISION_MAKER =
                new Actor(new UserId("decision-maker-1"), Set.of(Role.DECISION_MAKER));

        private final FundingCall stored =
                fundingCall("NBH-SAVE", NOW.minus(Duration.ofDays(30)), NOW.plus(Duration.ofDays(60)));

        @Test
        @DisplayName("saves the committed amount and increments the version")
        void savesTheCommittedAmountAndIncrementsTheVersion() {
            // given
            insert(stored);
            FundingCall loaded = fundingCalls.findById(stored.id()).orElseThrow();
            loaded.commitGrant(euros("7000.00"), DECISION_MAKER, NOW);

            // when
            fundingCalls.save(loaded);

            // then
            entityManager.clear();
            assertThat(fundingCalls.findById(stored.id()))
                    .get()
                    .extracting(call -> call.budget().committed(), FundingCall::version)
                    .containsExactly(euros("19500.00"), 4L);
        }

        @Test
        @DisplayName("refuses a call read before its last change was saved")
        void refusesACallReadBeforeItsLastChangeWasSaved() {
            // given
            insert(stored);
            FundingCall first = fundingCalls.findById(stored.id()).orElseThrow();
            FundingCall second = fundingCalls.findById(stored.id()).orElseThrow();
            first.commitGrant(euros("7000.00"), DECISION_MAKER, NOW);
            fundingCalls.save(first);
            second.commitGrant(euros("9000.00"), DECISION_MAKER, NOW);

            // when
            Throwable thrown = catchThrowable(() -> fundingCalls.save(second));

            // then
            assertThat(thrown)
                    .isInstanceOfSatisfying(
                            ConflictException.class,
                            conflict -> assertThat(conflict.code().name()).isEqualTo("CONCURRENT_UPDATE"));
        }

        @Test
        @DisplayName("refuses to overwrite a change someone else saved at the same time")
        void refusesToOverwriteAChangeSomeoneElseSavedAtTheSameTime() {
            // given
            insert(stored);
            FundingCall loaded = fundingCalls.findById(stored.id()).orElseThrow();
            jdbc.sql("""
                            UPDATE civicgrant.funding_call
                            SET committed_amount = committed_amount + 9000.00, version = version + 1
                            WHERE id = :id
                            """).param("id", stored.id().value()).update();
            loaded.commitGrant(euros("7000.00"), DECISION_MAKER, NOW);

            // when
            Throwable thrown = catchThrowable(() -> fundingCalls.save(loaded));

            // then
            assertThat(thrown)
                    .isInstanceOfSatisfying(
                            ConflictException.class,
                            conflict -> assertThat(conflict.code().name()).isEqualTo("CONCURRENT_UPDATE"));
        }
    }

    @Nested
    @DisplayName("Saving a correction")
    class SavingACorrection {

        private static final Actor PROGRAMME_MANAGER =
                new Actor(new UserId("programme-manager-1"), Set.of(Role.PROGRAMME_MANAGER));
        private static final LocalizedText FIRST = new LocalizedText("In Gent.", "À Gand.");
        private static final LocalizedText SECOND = new LocalizedText("Voor iedereen.", "Pour tous.");
        private static final LocalizedText THIRD = new LocalizedText("Zonder winst.", "Sans but lucratif.");

        static Stream<Arguments> newConditions() {
            return Stream.of(
                    arguments(named("fewer conditions", List.of(FIRST))),
                    arguments(named("more conditions", List.of(FIRST, SECOND, THIRD))));
        }

        @ParameterizedTest(name = "{0}")
        @MethodSource("newConditions")
        @DisplayName("replaces every corrected column and the conditions")
        void replacesEveryCorrectedColumnAndTheConditions(List<LocalizedText> newConditions) {
            // given
            FundingCall stored = newFundingCall("NBH-CORRECT");
            insert(stored);
            FundingCall call = fundingCalls.findById(stored.id()).orElseThrow();
            call.correct(
                    call.announcement()
                            .correctedTo(
                                    new LocalizedText("Nieuwe titel", "Nouveau titre"),
                                    new LocalizedText("Nieuw doel.", "Nouvel objectif."),
                                    newConditions),
                    new SubmissionPeriod(NOW.plus(Duration.ofDays(20)), NOW.plus(Duration.ofDays(140))),
                    euros("90000.00"),
                    euros("30000.00"),
                    PROGRAMME_MANAGER,
                    NOW);

            // when
            fundingCalls.save(call);

            // then
            entityManager.clear();
            assertThat(fundingCalls.findById(stored.id()))
                    .get()
                    .usingRecursiveComparison()
                    .ignoringFields("version", "events")
                    .isEqualTo(call);
        }
    }

    @Nested
    @DisplayName("Storing a new call")
    class StoringANewCall {

        private final FundingCall opened = newFundingCall("NBH-NEW");

        @Test
        @DisplayName("stores every column of a call that was never stored")
        void storesEveryColumnOfACallThatWasNeverStored() {
            // when
            fundingCalls.save(opened);

            // then
            entityManager.clear();
            assertThat(fundingCalls.findById(opened.id()))
                    .get()
                    .usingRecursiveComparison()
                    .isEqualTo(opened);
        }

        @Test
        @DisplayName("refuses a second call with a reference that's already taken")
        void refusesASecondCallWithAReferenceThatsAlreadyTaken() {
            // given
            insert(fundingCall("NBH-NEW", NOW.minus(Duration.ofDays(30)), NOW.plus(Duration.ofDays(60))));

            // when
            Throwable thrown = catchThrowable(() -> fundingCalls.save(opened));

            // then
            assertThat(thrown)
                    .isInstanceOfSatisfying(
                            ConflictException.class,
                            conflict -> assertThat(conflict.code().name()).isEqualTo("FUNDING_CALL_REFERENCE_TAKEN"));
        }
    }

    private static FundingCall fundingCall(String reference, Instant opensAt, Instant closesAt) {
        return FundingCall.restore(
                FundingCallId.generate(),
                new FundingCallReference(reference),
                announcement("Buurtprojecten 2026", "Projets de quartier 2026"),
                new SubmissionPeriod(opensAt, closesAt),
                new BudgetEnvelope(euros("50000.00"), euros("12500.00"), euros("15000.00")),
                3,
                Instant.parse("2026-01-10T09:00:00Z"));
    }

    private static FundingCall newFundingCall(String reference) {
        return FundingCall.restore(
                FundingCallId.generate(),
                new FundingCallReference(reference),
                announcement("Groene daken 2027", "Toitures vertes 2027"),
                new SubmissionPeriod(NOW.plus(Duration.ofDays(14)), NOW.plus(Duration.ofDays(120))),
                new BudgetEnvelope(euros("80000.00"), euros("0.00"), euros("20000.00")),
                0,
                NOW);
    }

    private static FundingCallAnnouncement announcement(String titleNl, String titleFr) {
        return FundingCallAnnouncement.of(
                new LocalizedText(titleNl, titleFr),
                new LocalizedText("Projecten voor de buurt.", "Des projets pour le quartier."),
                List.of(
                        new LocalizedText("Het project vindt plaats in Brussel.", "Le projet se déroule à Bruxelles."),
                        new LocalizedText("Iedereen is welkom.", "Tout le monde est bienvenu.")));
    }

    private void insert(FundingCall fundingCall) {
        jdbc.sql("""
                        INSERT INTO civicgrant.funding_call (id, reference, title_nl, title_fr, purpose_nl, purpose_fr,
                            opens_at, closes_at, total_budget, committed_amount, max_amount_per_application, version, created_at)
                        VALUES (:id, :reference, :titleNl, :titleFr, :purposeNl, :purposeFr,
                            :opensAt, :closesAt, :totalBudget, :committedAmount, :maxAmountPerApplication, :version, :createdAt)
                        """)
                .param("id", fundingCall.id().value())
                .param("reference", fundingCall.reference().value())
                .param("titleNl", fundingCall.title().nl())
                .param("titleFr", fundingCall.title().fr())
                .param("purposeNl", fundingCall.purpose().nl())
                .param("purposeFr", fundingCall.purpose().fr())
                .param("opensAt", utc(fundingCall.submissionPeriod().opensAt()))
                .param("closesAt", utc(fundingCall.submissionPeriod().closesAt()))
                .param("totalBudget", fundingCall.budget().total().amount())
                .param("committedAmount", fundingCall.budget().committed().amount())
                .param(
                        "maxAmountPerApplication",
                        fundingCall.budget().capPerApplication().amount())
                .param("version", fundingCall.version())
                .param("createdAt", utc(fundingCall.createdAt()))
                .update();
        // Last one first, so a load that ignores the position gets them in the wrong order.
        for (int position = fundingCall.conditions().size() - 1; position >= 0; position--) {
            insert(fundingCall.conditions().get(position), position, fundingCall.id());
        }
    }

    private void insert(EligibilityCondition condition, int position, FundingCallId fundingCallId) {
        jdbc.sql("""
                        INSERT INTO civicgrant.eligibility_condition (id, funding_call_id, position, text_nl, text_fr)
                        VALUES (:id, :fundingCallId, :position, :textNl, :textFr)
                        """)
                .param("id", condition.id().value())
                .param("fundingCallId", fundingCallId.value())
                .param("position", position)
                .param("textNl", condition.text().nl())
                .param("textFr", condition.text().fr())
                .update();
    }

    private static OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
