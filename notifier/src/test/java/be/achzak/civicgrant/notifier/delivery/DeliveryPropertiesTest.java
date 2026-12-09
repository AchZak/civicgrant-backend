package be.achzak.civicgrant.notifier.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import java.net.URI;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Delivery settings")
class DeliveryPropertiesTest {

    @Test
    @DisplayName("refuses a frontend that isn't served over https, so no e-mail links to plain http")
    void refusesAFrontendNotServedOverHttps() {
        // given
        URI plainHttp = URI.create("http://civicgrant.test");

        // when
        Throwable thrown = catchThrowable(() -> new DeliveryProperties(plainHttp));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("https");
    }
}
