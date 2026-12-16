package be.achzak.civicgrant.api.audit;

import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.api.generated.model.HistoryStepDto;
import be.achzak.civicgrant.core.audit.application.port.in.HistoryStep;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

@DisplayName("Application history API mapping")
class ApplicationHistoryApiMapperTest {

    @ParameterizedTest(name = "{0}")
    @EnumSource(HistoryStep.class)
    @DisplayName("maps every step of the domain to the contract")
    void mapsEveryStepOfTheDomainToTheContract(HistoryStep step) {
        // when
        HistoryStepDto mapped = ApplicationHistoryApiMapper.toDto(step);

        // then
        assertThat(mapped.name()).isEqualTo(step.name());
    }
}
