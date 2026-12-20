package be.achzak.civicgrant.notifier.graph;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServiceUnavailable;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenCredential;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import reactor.core.publisher.Mono;

@RestClientTest(GraphRecipientDirectory.class)
@Import(GraphRecipientDirectoryTest.FakeIdentity.class)
@DisplayName("Recipient directory in Microsoft Graph")
class GraphRecipientDirectoryTest {

    private static final String APPLICANT = "5d7e1c2a-3b4f-4e6d-9a8b-0c1d2e3f4a5b";
    private static final String USER_URL = "https://graph.microsoft.com/v1.0/users/" + APPLICANT + "?$select=mail";

    @Autowired
    private GraphRecipientDirectory directory;

    @Autowired
    private MockRestServiceServer graph;

    @Test
    @DisplayName("reads the user's mail with the identity's token")
    void readsTheUsersMailWithTheIdentitysToken() {
        // given
        graph.expect(requestTo(USER_URL))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer graph-token"))
                .andRespond(withSuccess("{\"mail\":\"vzw.de.buurt@example.org\"}", MediaType.APPLICATION_JSON));

        // when
        Optional<String> address = directory.addressOf(APPLICANT);

        // then
        assertThat(address).contains("vzw.de.buurt@example.org");
    }

    @Test
    @DisplayName("finds no address for a user without mail")
    void findsNoAddressForAUserWithoutMail() {
        // given
        graph.expect(requestTo(USER_URL)).andRespond(withSuccess("{\"mail\":null}", MediaType.APPLICATION_JSON));

        // when
        Optional<String> address = directory.addressOf(APPLICANT);

        // then
        assertThat(address).isEmpty();
    }

    @Test
    @DisplayName("finds no address for a user who no longer exists")
    void findsNoAddressForAUserWhoNoLongerExists() {
        // given
        graph.expect(requestTo(USER_URL)).andRespond(withResourceNotFound());

        // when
        Optional<String> address = directory.addressOf(APPLICANT);

        // then
        assertThat(address).isEmpty();
    }

    @Test
    @DisplayName("fails when Graph can't answer now, so the message is tried again")
    void failsWhenGraphCannotAnswerNow() {
        // given
        graph.expect(requestTo(USER_URL)).andRespond(withServiceUnavailable());

        // when
        Throwable thrown = catchThrowable(() -> directory.addressOf(APPLICANT));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("503");
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class FakeIdentity {

        @Bean
        TokenCredential notifierIdentity() {
            return request -> Mono.just(
                    new AccessToken("graph-token", OffsetDateTime.now().plusHours(1)));
        }
    }
}
