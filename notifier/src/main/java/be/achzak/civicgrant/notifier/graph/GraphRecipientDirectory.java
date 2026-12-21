package be.achzak.civicgrant.notifier.graph;

import be.achzak.civicgrant.notifier.delivery.RecipientDirectory;
import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;
import java.util.Optional;
import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

// Graph through RestClient and the identity's token: one call doesn't need the Graph SDK.
@Component
class GraphRecipientDirectory implements RecipientDirectory {

    private static final TokenRequestContext GRAPH_TOKEN_REQUEST =
            new TokenRequestContext().addScopes("https://graph.microsoft.com/.default");

    private final RestClient graph;

    GraphRecipientDirectory(RestClient.Builder builder, TokenCredential identity) {
        this.graph = builder.baseUrl("https://graph.microsoft.com/v1.0")
                .requestInterceptor((request, body, execution) -> {
                    request.getHeaders()
                            .setBearerAuth(
                                    identity.getTokenSync(GRAPH_TOKEN_REQUEST).getToken());
                    return execution.execute(request, body);
                })
                .build();
    }

    // Only mail: otherMails is a loose list of extra addresses, no sign of where the applicant reads.
    @Override
    public Optional<String> addressOf(String objectId) {
        return graph.get().uri("/users/{id}?$select=mail", objectId).exchangeForRequiredValue((request, response) -> {
            if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
                return Optional.empty();
            }
            if (response.getStatusCode().isError()) {
                throw new IllegalStateException("Microsoft Graph answered " + response.getStatusCode());
            }
            return Optional.ofNullable(response.bodyTo(GraphUser.class))
                    .map(GraphUser::mail)
                    .filter(mail -> !mail.isBlank());
        });
    }

    private record GraphUser(@Nullable String mail) {}
}
