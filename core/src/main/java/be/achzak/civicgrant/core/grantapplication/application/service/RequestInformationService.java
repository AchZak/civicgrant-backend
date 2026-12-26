package be.achzak.civicgrant.core.grantapplication.application.service;

import be.achzak.civicgrant.core.common.application.port.out.DomainEventPublisher;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationCommand;
import be.achzak.civicgrant.core.grantapplication.application.port.in.RequestInformationUseCase;
import be.achzak.civicgrant.core.grantapplication.application.port.out.GrantApplicationRepository;
import be.achzak.civicgrant.core.grantapplication.domain.GrantApplication;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RequestInformationService implements RequestInformationUseCase {

    private final GrantApplicationRepository applications;
    private final DomainEventPublisher events;
    private final Clock clock;

    @Override
    @Transactional
    public void request(RequestInformationCommand command) {
        command.actor().requireAnyRole(Role.ASSESSOR);
        GrantApplication application = applications.getById(command.applicationId());
        application.requestInformation(command.question(), command.replyBy(), command.actor(), clock.instant());
        applications.save(application);
        events.publish(application.pullEvents());
    }
}
