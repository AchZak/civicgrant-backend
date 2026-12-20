package be.achzak.civicgrant.notifier.email;

import com.azure.core.credential.TokenCredential;
import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipeline;
import com.azure.core.http.HttpPipelineBuilder;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.BearerTokenAuthenticationPolicy;
import com.azure.core.http.policy.RetryPolicy;
import com.azure.core.util.Context;
import com.azure.core.util.UrlBuilder;
import java.util.UUID;
import tools.jackson.databind.json.JsonMapper;

// The Email SDK only polls the operations it starts itself: this reads one by its Operation-Id.
final class EmailOperations {

    private static final String API_VERSION = "2025-09-01";

    private final HttpPipeline pipeline;
    private final String endpoint;

    EmailOperations(EmailProperties properties, TokenCredential identity, HttpClient httpClient) {
        this.endpoint = properties.endpoint();
        this.pipeline = new HttpPipelineBuilder()
                .httpClient(httpClient)
                .policies(
                        new RetryPolicy(),
                        new BearerTokenAuthenticationPolicy(identity, "https://communication.azure.com//.default"))
                .build();
    }

    String statusOf(UUID operationId) {
        String url = UrlBuilder.parse(endpoint)
                .setPath("/emails/operations/" + operationId)
                .setQueryParameter("api-version", API_VERSION)
                .toString();
        try (HttpResponse response = pipeline.sendSync(new HttpRequest(HttpMethod.GET, url), Context.NONE)) {
            if (response.getStatusCode() != 200) {
                throw new IllegalStateException("Communication Services answered " + response.getStatusCode()
                        + " for operation " + operationId);
            }
            return JsonMapper.shared()
                    .readTree(response.getBodyAsBinaryData().toBytes())
                    .at("/status")
                    .asString();
        }
    }
}
