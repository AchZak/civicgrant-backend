package be.achzak.civicgrant.core.fundingcall.application.service;

import be.achzak.civicgrant.core.common.application.port.out.DomainEventPublisher;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallCommand;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.out.FundingCallRepository;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CorrectFundingCallService implements CorrectFundingCallUseCase {

    private final FundingCallRepository fundingCalls;
    private final DomainEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional
    public void correct(CorrectFundingCallCommand command) {
        command.actor().requireAnyRole(Role.PROGRAMME_MANAGER);
        FundingCall fundingCall = fundingCalls.getById(command.fundingCallId());
        fundingCall.correct(
                fundingCall.announcement().correctedTo(command.title(), command.purpose(), command.conditions()),
                command.submissionPeriod(),
                command.totalBudget(),
                command.capPerApplication(),
                command.actor(),
                clock.instant());
        fundingCalls.save(fundingCall);
        events.publish(fundingCall.pullEvents());
    }
}
