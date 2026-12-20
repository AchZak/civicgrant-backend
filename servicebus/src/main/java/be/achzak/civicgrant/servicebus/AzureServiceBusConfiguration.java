package be.achzak.civicgrant.servicebus;

import com.azure.identity.ManagedIdentityCredentialBuilder;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AzureServiceBusProperties.class)
class AzureServiceBusConfiguration {

    @Bean
    ServiceBusSenderClient notificationSender(AzureServiceBusProperties properties) {
        return clientFor(properties).sender().queueName(properties.queue()).buildClient();
    }

    private static ServiceBusClientBuilder clientFor(AzureServiceBusProperties properties) {
        if (properties.usesEmulator()) {
            return new ServiceBusClientBuilder().connectionString(properties.connectionString());
        }
        return new ServiceBusClientBuilder()
                .fullyQualifiedNamespace(properties.namespace())
                .credential(new ManagedIdentityCredentialBuilder()
                        .clientId(properties.clientId())
                        .build());
    }
}
