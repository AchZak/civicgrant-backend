package be.achzak.civicgrant.core.fundingcall.application.port.out;

import be.achzak.civicgrant.core.fundingcall.domain.FundingCall;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallId;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryFundingCallRepository implements FundingCallRepository {

    private final Map<FundingCallId, FundingCall> fundingCalls = new LinkedHashMap<>();

    public InMemoryFundingCallRepository(FundingCall... fundingCalls) {
        for (FundingCall fundingCall : fundingCalls) {
            this.fundingCalls.put(fundingCall.id(), fundingCall);
        }
    }

    @Override
    public Optional<FundingCall> findById(FundingCallId id) {
        return Optional.ofNullable(fundingCalls.get(id));
    }

    @Override
    public List<FundingCall> findWithStatusAt(FundingCallStatus status, Instant moment) {
        return fundingCalls.values().stream()
                .filter(fundingCall -> fundingCall.submissionPeriod().statusAt(moment) == status)
                .toList();
    }

    @Override
    public void save(FundingCall fundingCall) {
        fundingCalls.put(fundingCall.id(), fundingCall);
    }
}
