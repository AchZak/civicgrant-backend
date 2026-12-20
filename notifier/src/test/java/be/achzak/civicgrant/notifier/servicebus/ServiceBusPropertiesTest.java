package be.achzak.civicgrant.notifier.servicebus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Service Bus settings of the notifier")
class ServiceBusPropertiesTest {

    private static final String NAMESPACE = "sb-civicgrant-tst.servicebus.windows.net";
    private static final String QUEUE = "applicant-notifications";

    @Test
    @DisplayName("accepts a namespace, read with the notifier's identity on Azure")
    void acceptsANamespace() {
        // when
        ServiceBusProperties properties = new ServiceBusProperties(NAMESPACE, QUEUE, null);

        // then
        assertThat(properties.usesEmulator()).isFalse();
    }

    @Test
    @DisplayName("accepts a connection string, for the emulator")
    void acceptsAConnectionString() {
        // when
        ServiceBusProperties properties =
                new ServiceBusProperties(null, QUEUE, "Endpoint=sb://localhost;UseDevelopmentEmulator=true;");

        // then
        assertThat(properties.usesEmulator()).isTrue();
    }

    @Test
    @DisplayName("refuses to start without a queue")
    void refusesToStartWithoutAQueue() {
        // when
        Throwable thrown = catchThrowable(() -> new ServiceBusProperties(NAMESPACE, " ", null));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("queue");
    }

    @Test
    @DisplayName("refuses to start with neither a namespace nor a connection string")
    void refusesToStartWithNeitherANamespaceNorAConnectionString() {
        // when
        Throwable thrown = catchThrowable(() -> new ServiceBusProperties(null, QUEUE, " "));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("namespace");
    }
}
