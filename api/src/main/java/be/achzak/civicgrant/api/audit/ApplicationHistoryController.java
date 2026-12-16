package be.achzak.civicgrant.api.audit;

import be.achzak.civicgrant.api.generated.api.ApplicationHistoryApi;
import be.achzak.civicgrant.api.generated.model.HistoryEntryCollectionDto;
import be.achzak.civicgrant.api.security.CurrentActor;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryQuery;
import be.achzak.civicgrant.core.audit.application.port.in.ListApplicationHistoryUseCase;
import be.achzak.civicgrant.core.grantapplication.domain.ApplicationId;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
class ApplicationHistoryController implements ApplicationHistoryApi {

    private final ListApplicationHistoryUseCase listApplicationHistory;
    private final CurrentActor currentActor;

    @Override
    public ResponseEntity<HistoryEntryCollectionDto> listApplicationHistory(UUID applicationId) {
        ListApplicationHistoryQuery query =
                new ListApplicationHistoryQuery(new ApplicationId(applicationId), currentActor.get());
        return ResponseEntity.ok(ApplicationHistoryApiMapper.toDto(listApplicationHistory.list(query)));
    }
}
