package be.achzak.civicgrant.core.fundingcall.application.service;

import be.achzak.civicgrant.core.common.application.port.out.DomainEventPublisher;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.application.port.in.LaunchFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.LaunchFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallRepository;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallAnnouncement;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class LaunchFundingCallService implements LaunchFundingCallUseCase {

    private final FundingCallRepository fundingCalls;
    private final DomainEventPublisher events;
    private final Clock clock;

    // A reference that's already taken is refused by the repository's save, as FUNDING_CALL_REFERENCE_TAKEN.
    @Override
    @Transactional
    public FundingCallId launch(LaunchFundingCallCommand command) {
        command.actor().requireAnyRole(Role.PROGRAMME_MANAGER);
        FundingCall fundingCall = FundingCall.launch(
                command.reference(),
                FundingCallAnnouncement.of(command.title(), command.purpose(), command.conditions()),
                command.submissionPeriod(),
                command.totalBudget(),
                command.capPerApplication(),
                command.actor(),
                clock.instant());
        fundingCalls.save(fundingCall);
        events.publish(fundingCall.pullEvents());
        return fundingCall.id();
    }
}
