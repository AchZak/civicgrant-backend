package be.achzak.civicgrant.blobstorage;

import org.jspecify.annotations.Nullable;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.StringUtils;

// Either an emulator connection string (local, tests) or an endpoint with the identity's client id (Azure).
@ConfigurationProperties("civicgrant.documents")
record AzureBlobStorageProperties(
        @Nullable String endpoint,
        String container,
        @Nullable String clientId,
        @Nullable String connectionString) {

    AzureBlobStorageProperties {
        if (!StringUtils.hasText(container)) {
            throw new IllegalStateException("civicgrant.documents.container must be set");
        }
        if (!StringUtils.hasText(connectionString)
                && !(StringUtils.hasText(endpoint) && StringUtils.hasText(clientId))) {
            throw new IllegalStateException(
                    "Set civicgrant.documents.endpoint and client-id (Azure), or connection-string (emulator)");
        }
    }

    boolean usesEmulator() {
        return StringUtils.hasText(connectionString);
    }
}
