package be.achzak.civicgrant.notifier.delivery;

import java.net.URI;
import java.util.UUID;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.web.util.UriComponentsBuilder;

@ConfigurationProperties("civicgrant.notifier")
record DeliveryProperties(URI frontendUrl) {

    DeliveryProperties {
        if (frontendUrl == null || !"https".equals(frontendUrl.getScheme())) {
            throw new IllegalStateException("civicgrant.notifier.frontend-url must be an https address");
        }
    }

    URI applicationPage(UUID applicationId) {
        return UriComponentsBuilder.fromUri(frontendUrl)
                .pathSegment("applications", applicationId.toString())
                .build()
                .toUri();
    }
}
