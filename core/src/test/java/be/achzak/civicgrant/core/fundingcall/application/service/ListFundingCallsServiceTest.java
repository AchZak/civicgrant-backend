package be.achzak.civicgrant.core.fundingcall.application.service;

import static be.achzak.civicgrant.core.common.domain.identity.Actors.anApplicant;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.OPENS_AT;
import static be.achzak.civicgrant.core.fundingcall.domain.FundingCallBuilder.aFundingCall;
import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.out.InMemoryFundingCallRepository;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Listing funding calls")
class ListFundingCallsServiceTest {

    private static final Instant NOW = Instant.parse("2026-04-15T10:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final FundingCall open = aFundingCall().withReference("OPEN-2026").build();

    @Test
    @DisplayName("lists the open calls closing soonest first, then by reference")
    void listsTheOpenCallsClosingSoonestFirstThenByReference() {
        // given
        FundingCall closingLater = callBetween("ARTS-2026", OPENS_AT, NOW.plus(Duration.ofDays(60)));
        FundingCall sport = callBetween("SPORT-2026", OPENS_AT, NOW.plus(Duration.ofDays(10)));
        FundingCall culture = callBetween("CULTURE-2026", OPENS_AT, NOW.plus(Duration.ofDays(10)));
        FundingCall upcoming = callBetween("LATER-2026", NOW.plus(Duration.ofDays(1)), NOW.plus(Duration.ofDays(30)));
        ListFundingCallsService service = serviceWith(closingLater, sport, culture, upcoming);

        // when
        List<FundingCall> calls = service.list(new ListFundingCallsQuery(FundingCallStatus.OPEN, anApplicant()));

        // then
        assertThat(calls).containsExactly(culture, sport, closingLater);
    }

    @Test
    @DisplayName("lists the upcoming calls opening soonest first, then by reference")
    void listsTheUpcomingCallsOpeningSoonestFirstThenByReference() {
        // given
        FundingCall openingLater =
                callBetween("ARTS-2026", NOW.plus(Duration.ofDays(30)), NOW.plus(Duration.ofDays(90)));
        FundingCall sport = callBetween("SPORT-2026", NOW.plus(Duration.ofDays(5)), NOW.plus(Duration.ofDays(90)));
        FundingCall culture = callBetween("CULTURE-2026", NOW.plus(Duration.ofDays(5)), NOW.plus(Duration.ofDays(60)));
        ListFundingCallsService service = serviceWith(openingLater, sport, culture, open);

        // when
        List<FundingCall> calls = service.list(new ListFundingCallsQuery(FundingCallStatus.UPCOMING, anApplicant()));

        // then
        assertThat(calls).containsExactly(culture, sport, openingLater);
    }

    @Test
    @DisplayName("lists the closed calls most recently closed first, then by reference")
    void listsTheClosedCallsMostRecentlyClosedFirstThenByReference() {
        // given
        Instant longAgo = NOW.minus(Duration.ofDays(400));
        FundingCall closedLongAgo = callBetween("ARTS-2025", longAgo, NOW.minus(Duration.ofDays(200)));
        FundingCall sport = callBetween("SPORT-2026", longAgo, NOW.minus(Duration.ofDays(5)));
        FundingCall culture = callBetween("CULTURE-2026", longAgo, NOW.minus(Duration.ofDays(5)));
        ListFundingCallsService service = serviceWith(closedLongAgo, sport, culture, open);

        // when
        List<FundingCall> calls = service.list(new ListFundingCallsQuery(FundingCallStatus.CLOSED, anApplicant()));

        // then
        assertThat(calls).containsExactly(culture, sport, closedLongAgo);
    }

    private static ListFundingCallsService serviceWith(FundingCall... stored) {
        return new ListFundingCallsService(new InMemoryFundingCallRepository(stored), CLOCK);
    }

    private static FundingCall callBetween(String reference, Instant opensAt, Instant closesAt) {
        return aFundingCall()
                .withReference(reference)
                .withSubmissionPeriod(opensAt, closesAt)
                .build();
    }
}
