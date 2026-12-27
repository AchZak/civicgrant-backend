package be.achzak.civicgrant.api.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@ApiWebMvcTest(CurrentUserController.class)
@DisplayName("Protected resource metadata")
class ProtectedResourceMetadataTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    @DisplayName("tells a client without a token where to sign in and which scope to ask for")
    void tellsAClientWhereToSignInAndWhichScopeToAskFor() {
        // when
        MvcTestResult result =
                mvc.get().uri("/.well-known/oauth-protected-resource").exchange();

        // then
        assertThat(result).hasStatus(HttpStatus.OK).bodyJson().isStrictlyEqualTo("""
                {
                  "resource": "http://localhost",
                  "authorization_servers": ["https://issuer.test/v2.0"],
                  "scopes_supported": ["api://civicgrant-api-test/access_as_user"],
                  "bearer_methods_supported": ["header"],
                  "tls_client_certificate_bound_access_tokens": false
                }
                """);
    }
}
