package be.achzak.civicgrant.persistence.fundingcall;

import static be.achzak.civicgrant.core.common.domain.Money.euros;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus.CLOSED;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus.OPEN;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus.UPCOMING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.application.paging.PageRequest;
import be.achzak.civicgrant.core.common.domain.LocalizedText;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallRepository;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallSearch;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSearchCriteria;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;
import be.achzak.civicgrant.core.fundingcall.domain.BudgetEnvelope;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallAnnouncement;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallReference;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import be.achzak.civicgrant.core.fundingcall.domain.SubmissionPeriod;
import be.achzak.civicgrant.persistence.PersistenceTest;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;

@PersistenceTest
@DisplayName("Funding call search")
class FundingCallSearchPersistenceAdapterTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");
    private static final Set<FundingCallStatus> ANY_STATUS = Set.of();
    private static final PageRequest FIRST_PAGE = new PageRequest(1, 20);

    @Autowired
    private FundingCallSearch search;

    @Autowired
    private FundingCallRepository fundingCalls;

    @Test
    @DisplayName("lists open calls closing soonest, then upcoming opening soonest, then most recently closed")
    void listsOpenThenUpcomingThenClosedCallsEachByTheirOwnDate() {
        // given
        store("A-CLOSED-LONG-AGO", inDays(-400), inDays(-200));
        store("B-CLOSED-LAST-WEEK", inDays(-300), inDays(-7));
        store("C-OPENS-NEXT-MONTH", inDays(30), inDays(40));
        store("D-OPENS-TOMORROW", inDays(1), inDays(90));
        store("E-CLOSES-LATER", inDays(-60), inDays(60));
        store("F-CLOSES-SOON", inDays(-5), inDays(10));

        // when
        Page<FundingCallSummary> page = search(ANY_STATUS, FIRST_PAGE);

        // then
        assertThat(referencesOf(page))
                .containsExactly(
                        "F-CLOSES-SOON",
                        "E-CLOSES-LATER",
                        "D-OPENS-TOMORROW",
                        "C-OPENS-NEXT-MONTH",
                        "B-CLOSED-LAST-WEEK",
                        "A-CLOSED-LONG-AGO");
    }

    @Test
    @DisplayName("lists calls that share their status's date by reference, whatever their other date")
    void listsCallsThatShareTheirStatusDateByReference() {
        // given
        store("OPEN-B", inDays(-9), inDays(10));
        store("OPEN-A", inDays(-5), inDays(10));
        store("UPCOMING-B", inDays(5), inDays(60));
        store("UPCOMING-A", inDays(5), inDays(90));
        store("CLOSED-B", inDays(-90), inDays(-5));
        store("CLOSED-A", inDays(-60), inDays(-5));

        // when
        Page<FundingCallSummary> page = search(ANY_STATUS, FIRST_PAGE);

        // then
        assertThat(referencesOf(page))
                .containsExactly("OPEN-A", "OPEN-B", "UPCOMING-A", "UPCOMING-B", "CLOSED-A", "CLOSED-B");
    }

    static Stream<Arguments> callsByStatus() {
        return Stream.of(
                arguments(Set.of(OPEN), List.of("OPENS-NOW")),
                arguments(Set.of(UPCOMING), List.of("OPENS-IN-A-SECOND")),
                arguments(Set.of(CLOSED), List.of("CLOSES-NOW")),
                arguments(Set.of(OPEN, CLOSED), List.of("OPENS-NOW", "CLOSES-NOW")));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("callsByStatus")
    @DisplayName("keeps only the statuses asked for, to the exact opening and closing moment")
    void keepsOnlyTheStatusesAskedForToTheExactMoment(Set<FundingCallStatus> statuses, List<String> expected) {
        // given
        store("OPENS-NOW", NOW, inDays(10));
        store("OPENS-IN-A-SECOND", NOW.plusSeconds(1), inDays(30));
        store("CLOSES-NOW", inDays(-30), NOW);

        // when
        Page<FundingCallSummary> page = search(statuses, FIRST_PAGE);

        // then
        assertThat(referencesOf(page)).containsExactlyElementsOf(expected);
        assertThat(page.total()).isEqualTo(expected.size());
    }

    @Test
    @DisplayName("maps every field of a summary")
    void mapsEveryFieldOfASummary() {
        // given
        FundingCall stored = store("NBH-2026", inDays(-30), inDays(60));

        // when
        Page<FundingCallSummary> page = search(ANY_STATUS, FIRST_PAGE);

        // then
        assertThat(page.items())
                .containsExactly(new FundingCallSummary(
                        stored.id(),
                        new FundingCallReference("NBH-2026"),
                        new LocalizedText("Buurtprojecten 2026", "Projets de quartier 2026"),
                        new SubmissionPeriod(inDays(-30), inDays(60)),
                        new BudgetEnvelope(euros("50000.00"), euros("12500.00"), euros("15000.00"))));
    }

    @Test
    @DisplayName("returns the requested page and the total across all pages")
    void returnsTheRequestedPageAndTheTotalAcrossAllPages() {
        // given
        store("FIRST", inDays(-1), inDays(10));
        store("SECOND", inDays(-1), inDays(20));
        store("THIRD", inDays(-1), inDays(30));

        // when
        Page<FundingCallSummary> page = search(ANY_STATUS, new PageRequest(2, 2));

        // then
        assertThat(referencesOf(page)).containsExactly("THIRD");
        assertThat(page).extracting(Page::page, Page::pageSize, Page::total).containsExactly(2, 2, 3L);
    }

    @Test
    @DisplayName("returns an empty page however far past the last one, with the total")
    void returnsAnEmptyPageHoweverFarPastTheLastOneWithTheTotal() {
        // given
        store("NBH-2026", inDays(-30), inDays(60));

        // when
        Page<FundingCallSummary> page = search(ANY_STATUS, new PageRequest(Integer.MAX_VALUE, 100));

        // then
        assertThat(page.items()).isEmpty();
        assertThat(page.total()).isEqualTo(1);
    }

    private Page<FundingCallSummary> search(Set<FundingCallStatus> statuses, PageRequest pageRequest) {
        return search.search(new FundingCallSearchCriteria(statuses, NOW), pageRequest);
    }

    private FundingCall store(String reference, Instant opensAt, Instant closesAt) {
        FundingCall fundingCall = FundingCall.restore(
                FundingCallId.generate(),
                new FundingCallReference(reference),
                FundingCallAnnouncement.of(
                        new LocalizedText("Buurtprojecten 2026", "Projets de quartier 2026"),
                        new LocalizedText("Projecten voor de buurt.", "Des projets pour le quartier."),
                        List.of(
                                new LocalizedText("In Brussel.", "À Bruxelles."),
                                new LocalizedText("Iedereen is welkom.", "Tout le monde est bienvenu."))),
                new SubmissionPeriod(opensAt, closesAt),
                new BudgetEnvelope(euros("50000.00"), euros("12500.00"), euros("15000.00")),
                0,
                Instant.parse("2025-01-10T09:00:00Z"));
        fundingCalls.save(fundingCall);
        return fundingCall;
    }

    private static Instant inDays(int days) {
        return NOW.plus(Duration.ofDays(days));
    }

    private static List<String> referencesOf(Page<FundingCallSummary> page) {
        return page.items().stream().map(summary -> summary.reference().value()).toList();
    }
}
