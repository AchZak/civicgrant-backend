package be.achzak.civicgrant.servicebus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Azure Service Bus settings")
class AzureServiceBusPropertiesTest {

    private static final String NAMESPACE = "sb-civicgrant-tst.servicebus.windows.net";
    private static final String QUEUE = "applicant-notifications";
    private static final String CLIENT_ID = "78194fe8-832d-423d-9a6e-45f08e81a503";

    @Test
    @DisplayName("accepts a namespace with the identity's client id, for Azure")
    void acceptsANamespaceWithTheIdentitysClientId() {
        // when
        AzureServiceBusProperties properties = new AzureServiceBusProperties(NAMESPACE, QUEUE, CLIENT_ID, null);

        // then
        assertThat(properties.usesEmulator()).isFalse();
    }

    @Test
    @DisplayName("accepts a connection string, for the emulator")
    void acceptsAConnectionString() {
        // when
        AzureServiceBusProperties properties = new AzureServiceBusProperties(
                null, QUEUE, null, "Endpoint=sb://localhost;UseDevelopmentEmulator=true;");

        // then
        assertThat(properties.usesEmulator()).isTrue();
    }

    @Test
    @DisplayName("refuses to start without a queue")
    void refusesToStartWithoutAQueue() {
        // when
        Throwable thrown = catchThrowable(() -> new AzureServiceBusProperties(NAMESPACE, " ", CLIENT_ID, null));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("queue");
    }

    @Test
    @DisplayName("refuses a namespace without the identity's client id")
    void refusesANamespaceWithoutTheIdentitysClientId() {
        // when
        Throwable thrown = catchThrowable(() -> new AzureServiceBusProperties(NAMESPACE, QUEUE, null, null));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("client-id");
    }
}
