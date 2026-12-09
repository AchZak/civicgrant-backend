package be.achzak.civicgrant.notifier.email;

import org.springframework.boot.context.properties.ConfigurationProperties;

// The Communication Services endpoint and the address of its Azure-managed domain, such as
// DoNotReply@<id>.azurecomm.net.
@ConfigurationProperties("civicgrant.notifier.email")
record EmailProperties(String endpoint, String senderAddress) {

    EmailProperties {
        if (endpoint == null || endpoint.isBlank() || senderAddress == null || senderAddress.isBlank()) {
            throw new IllegalStateException("civicgrant.notifier.email.endpoint and sender-address must be set");
        }
    }
}
