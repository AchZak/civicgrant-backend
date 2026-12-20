package be.achzak.civicgrant.core.fundingcall.application.service;

import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallRepository;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ListFundingCallsService implements ListFundingCallsUseCase {

    private static final Comparator<FundingCall> OPENING_SOONEST_FIRST = Comparator.comparing(
                    (FundingCall call) -> call.submissionPeriod().opensAt())
            .thenComparing(call -> call.reference().value());
    private static final Comparator<FundingCall> CLOSING_SOONEST_FIRST = Comparator.comparing(
                    (FundingCall call) -> call.submissionPeriod().closesAt())
            .thenComparing(call -> call.reference().value());
    private static final Comparator<FundingCall> MOST_RECENTLY_CLOSED_FIRST = Comparator.comparing(
                    (FundingCall call) -> call.submissionPeriod().closesAt(), Comparator.reverseOrder())
            .thenComparing(call -> call.reference().value());

    private final FundingCallRepository fundingCalls;
    private final Clock clock;

    @Override
    @Transactional(readOnly = true)
    public List<FundingCall> list(ListFundingCallsQuery query) {
        query.actor().requireAnyRole(Role.APPLICANT, Role.ASSESSOR, Role.DECISION_MAKER, Role.PROGRAMME_MANAGER);
        return fundingCalls.findWithStatusAt(query.status(), clock.instant()).stream()
                .sorted(orderOf(query.status()))
                .toList();
    }

    private static Comparator<FundingCall> orderOf(FundingCallStatus status) {
        return switch (status) {
            case UPCOMING -> OPENING_SOONEST_FIRST;
            case OPEN -> CLOSING_SOONEST_FIRST;
            case CLOSED -> MOST_RECENTLY_CLOSED_FIRST;
        };
    }
}
