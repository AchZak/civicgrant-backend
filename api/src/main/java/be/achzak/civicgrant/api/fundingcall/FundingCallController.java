package be.achzak.civicgrant.api.fundingcall;

import be.achzak.civicgrant.api.generated.api.FundingCallsApi;
import be.achzak.civicgrant.api.generated.model.FundingCallCollectionDto;
import be.achzak.civicgrant.api.generated.model.FundingCallDto;
import be.achzak.civicgrant.api.generated.model.FundingCallStatusDto;
import be.achzak.civicgrant.api.generated.model.OpenFundingCallRequestDto;
import be.achzak.civicgrant.api.security.CurrentActor;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.application.port.in.GetFundingCallQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.GetFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.ListFundingCallsUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.OpenFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import java.net.URI;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequiredArgsConstructor
class FundingCallController implements FundingCallsApi {

    private final OpenFundingCallUseCase openFundingCall;
    private final ListFundingCallsUseCase listFundingCalls;
    private final GetFundingCallUseCase getFundingCall;
    private final CurrentActor currentActor;

    @Override
    public ResponseEntity<FundingCallDto> openFundingCall(OpenFundingCallRequestDto request) {
        Actor actor = currentActor.get();
        FundingCallId id = openFundingCall.open(FundingCallApiMapper.toCommand(request, actor));
        FundingCallDto opened = FundingCallApiMapper.toDto(getFundingCall.get(new GetFundingCallQuery(id, actor)));
        return ResponseEntity.created(locationOf(id)).body(opened);
    }

    @Override
    public ResponseEntity<FundingCallCollectionDto> listFundingCalls(@Nullable FundingCallStatusDto status) {
        ListFundingCallsQuery query = FundingCallApiMapper.toQuery(status, currentActor.get());
        return ResponseEntity.ok(FundingCallApiMapper.toDto(listFundingCalls.list(query)));
    }

    @Override
    public ResponseEntity<FundingCallDto> getFundingCall(UUID fundingCallId) {
        GetFundingCallQuery query = new GetFundingCallQuery(new FundingCallId(fundingCallId), currentActor.get());
        return ResponseEntity.ok(FundingCallApiMapper.toDto(getFundingCall.get(query)));
    }

    private static URI locationOf(FundingCallId id) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{fundingCallId}")
                .buildAndExpand(id.value())
                .toUri();
    }
}
