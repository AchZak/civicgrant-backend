package be.achzak.civicgrant.api.fundingcall;

import be.achzak.civicgrant.api.generated.api.FundingCallsApi;
import be.achzak.civicgrant.api.generated.model.CorrectFundingCallRequestDto;
import be.achzak.civicgrant.api.generated.model.FundingCallDto;
import be.achzak.civicgrant.api.generated.model.FundingCallPageDto;
import be.achzak.civicgrant.api.generated.model.FundingCallStatusDto;
import be.achzak.civicgrant.api.generated.model.LaunchFundingCallRequestDto;
import be.achzak.civicgrant.api.paging.PageLinks;
import be.achzak.civicgrant.api.security.CurrentActor;
import be.achzak.civicgrant.core.common.application.paging.Page;
import be.achzak.civicgrant.core.common.domain.identity.Actor;
import be.achzak.civicgrant.core.fundingcall.application.port.in.CorrectFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.GetFundingCallQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.GetFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.LaunchFundingCallUseCase;
import be.achzak.civicgrant.core.fundingcall.application.port.in.SearchFundingCallsQuery;
import be.achzak.civicgrant.core.fundingcall.application.port.in.SearchFundingCallsUseCase;
import be.achzak.civicgrant.core.fundingcall.application.search.FundingCallSummary;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequiredArgsConstructor
class FundingCallController implements FundingCallsApi {

    private final LaunchFundingCallUseCase launchFundingCall;
    private final CorrectFundingCallUseCase correctFundingCall;
    private final SearchFundingCallsUseCase searchFundingCalls;
    private final GetFundingCallUseCase getFundingCall;
    private final CurrentActor currentActor;

    @Override
    public ResponseEntity<FundingCallDto> launchFundingCall(LaunchFundingCallRequestDto request) {
        Actor actor = currentActor.get();
        FundingCallId id = launchFundingCall.launch(FundingCallApiMapper.toCommand(request, actor));
        return ResponseEntity.created(locationOf(id)).body(read(id, actor));
    }

    @Override
    public ResponseEntity<FundingCallDto> correctFundingCall(UUID fundingCallId, CorrectFundingCallRequestDto request) {
        Actor actor = currentActor.get();
        correctFundingCall.correct(FundingCallApiMapper.toCommand(fundingCallId, request, actor));
        return ResponseEntity.ok(read(new FundingCallId(fundingCallId), actor));
    }

    @Override
    public ResponseEntity<FundingCallPageDto> listFundingCalls(
            @Nullable List<FundingCallStatusDto> status, Integer page, Integer pageSize) {
        SearchFundingCallsQuery query = FundingCallApiMapper.toQuery(status, page, pageSize, currentActor.get());
        Page<FundingCallSummary> found = searchFundingCalls.search(query);
        return ResponseEntity.ok(FundingCallApiMapper.toDto(found, PageLinks.of(found, currentList(status))));
    }

    @Override
    public ResponseEntity<FundingCallDto> getFundingCall(UUID fundingCallId) {
        return ResponseEntity.ok(read(new FundingCallId(fundingCallId), currentActor.get()));
    }

    private FundingCallDto read(FundingCallId id, Actor actor) {
        return FundingCallApiMapper.toDto(getFundingCall.get(new GetFundingCallQuery(id, actor)));
    }

    private static UriComponentsBuilder currentList(@Nullable List<FundingCallStatusDto> status) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .queryParamIfPresent("status", Optional.ofNullable(status));
    }

    private static URI locationOf(FundingCallId id) {
        return ServletUriComponentsBuilder.fromCurrentRequestUri()
                .path("/{fundingCallId}")
                .buildAndExpand(id.value())
                .toUri();
    }
}
