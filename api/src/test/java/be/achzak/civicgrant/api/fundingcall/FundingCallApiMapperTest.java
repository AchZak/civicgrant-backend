package be.achzak.civicgrant.api.fundingcall;

import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.api.generated.model.FundingCallStatusDto;
import be.achzak.civicgrant.core.fundingcall.domain.FundingCallStatus;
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
        FundingCallStatus mapped = FundingCallApiMapper.toDomain(status);

        // then
        assertThat(mapped.name()).isEqualTo(status.name());
    }
}
