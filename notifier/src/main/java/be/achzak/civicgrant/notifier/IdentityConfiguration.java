package be.achzak.civicgrant.notifier;

import com.azure.core.credential.TokenCredential;
import com.azure.identity.ManagedIdentityCredentialBuilder;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(IdentityConfiguration.IdentityProperties.class)
class IdentityConfiguration {

    // The notifier's own managed identity, for Graph and Communication Services (and Service Bus on Azure).
    @Bean
    TokenCredential notifierIdentity(IdentityProperties properties) {
        return new ManagedIdentityCredentialBuilder()
                .clientId(properties.clientId())
                .build();
    }

    @ConfigurationProperties("civicgrant.notifier.identity")
    record IdentityProperties(String clientId) {

        IdentityProperties {
            if (clientId == null || clientId.isBlank()) {
                throw new IllegalStateException("civicgrant.notifier.identity.client-id must be set");
            }
        }
    }
}
