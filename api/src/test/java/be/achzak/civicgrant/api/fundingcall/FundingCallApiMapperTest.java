package be.achzak.civicgrant.api.fundingcall;

import static be.achzak.civicgrant.api.security.AccessTokens.actor;
import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.api.generated.model.FundingCallStatusDto;
import be.achzak.civicgrant.core.common.domain.identity.Role;
import be.achzak.civicgrant.core.fundingcall.application.port.in.SearchFundingCallsQuery;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("Funding call API mapping")
class FundingCallApiMapperTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(FundingCallStatusDto.class)
    @DisplayName("maps every status of the contract to the domain")
    void mapsEveryStatusOfTheContractToTheDomain(FundingCallStatusDto status) {
        // when
        SearchFundingCallsQuery query = FundingCallApiMapper.toQuery(List.of(status), 1, 20, actor(Role.APPLICANT));

        // then
        assertThat(query.statuses()).extracting(Enum::name).containsExactly(status.name());
    }
}
