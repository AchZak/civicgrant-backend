package be.achzak.civicgrant.notifier.email;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.notifier.delivery.Email;
import be.achzak.civicgrant.notifier.delivery.EmailRejectedException;
import com.azure.core.credential.AccessToken;
import com.azure.core.credential.TokenCredential;
import com.azure.core.exception.HttpResponseException;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpRequest;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@DisplayName("E-mail sender on Communication Services")
class CommunicationServicesEmailSenderTest {

    private static final UUID NOTIFICATION_ID = UUID.fromString("3f0c2a4e-8d1b-4c7a-9e55-1b2c3d4e5f60");
    private static final Email EMAIL =
            new Email("vzw.de.buurt@example.org", "Uw aanvraag CG-2026-000042 is ontvangen", "Beste aanvrager, ...");
    private static final EmailProperties PROPERTIES = new EmailProperties(
            "https://civicgrant-test.communication.azure.com", "DoNotReply@civicgrant-test.azurecomm.net");
    private static final TokenCredential IDENTITY = request ->
            Mono.just(new AccessToken("acs-token", OffsetDateTime.now().plusHours(1)));

    @Nested
    @DisplayName("Sending an e-mail")
    class Sending {

        @Test
        @DisplayName("sends the e-mail from the domain's address, with the notification's id as Operation-Id")
        void sendsTheEmailWithTheNotificationsIdAsOperationId() {
            // given
            FakeCommunicationServices service = new FakeCommunicationServices("Succeeded");
            CommunicationServicesEmailSender sender = senderOn(service);

            // when
            sender.send(EMAIL, NOTIFICATION_ID);

            // then
            HttpRequest sent = service.sends().getFirst();
            assertThat(service.sends()).hasSize(1);
            assertThat(sent.getHeaders().getValue(HttpHeaderName.fromString("Operation-Id")))
                    .isEqualTo(NOTIFICATION_ID.toString());
            JsonNode body =
                    JsonMapper.shared().readTree(sent.getBodyAsBinaryData().toBytes());
            assertThat(body.at("/senderAddress").asString()).isEqualTo("DoNotReply@civicgrant-test.azurecomm.net");
            assertThat(body.at("/recipients/to/0/address").asString()).isEqualTo("vzw.de.buurt@example.org");
            assertThat(body.at("/content/subject").asString()).isEqualTo("Uw aanvraag CG-2026-000042 is ontvangen");
            assertThat(body.at("/content/plainText").asString()).isEqualTo("Beste aanvrager, ...");
        }

        @Test
        @DisplayName("reports an e-mail Communication Services fails as rejected")
        void reportsAFailedEmailAsRejected() {
            // given
            CommunicationServicesEmailSender sender = senderOn(new FakeCommunicationServices("Failed"));

            // when
            Throwable thrown = catchThrowable(() -> sender.send(EMAIL, NOTIFICATION_ID));

            // then
            assertThat(thrown)
                    .isInstanceOf(EmailRejectedException.class)
                    .hasMessageContaining(NOTIFICATION_ID.toString());
        }
    }

    @Nested
    @DisplayName("Sending again with an Operation-Id already used")
    class SendingAgain {

        @Test
        @DisplayName("treats the e-mail as sent when the earlier operation succeeded")
        void treatsTheEmailAsSentWhenTheEarlierOperationSucceeded() {
            // given
            FakeCommunicationServices service =
                    FakeCommunicationServices.refusing("OperationIdAlreadyExists", "Succeeded");
            CommunicationServicesEmailSender sender = senderOn(service);

            // when
            Throwable thrown = catchThrowable(() -> sender.send(EMAIL, NOTIFICATION_ID));

            // then
            assertThat(thrown).isNull();
            assertThat(service.reads()).singleElement().satisfies(read -> {
                assertThat(read.getUrl().getPath()).isEqualTo("/emails/operations/" + NOTIFICATION_ID);
                assertThat(read.getHeaders().getValue(HttpHeaderName.AUTHORIZATION))
                        .isEqualTo("Bearer acs-token");
            });
        }

        @Test
        @DisplayName("reports the e-mail as rejected when the earlier operation failed")
        void reportsTheEmailAsRejectedWhenTheEarlierOperationFailed() {
            // given
            CommunicationServicesEmailSender sender =
                    senderOn(FakeCommunicationServices.refusing("OperationIdAlreadyExists", "Failed"));

            // when
            Throwable thrown = catchThrowable(() -> sender.send(EMAIL, NOTIFICATION_ID));

            // then
            assertThat(thrown)
                    .isInstanceOf(EmailRejectedException.class)
                    .hasMessageContaining(NOTIFICATION_ID.toString());
        }

        @Test
        @DisplayName("fails without rejecting while the earlier operation is still running, so it's tried again")
        void failsWithoutRejectingWhileTheEarlierOperationIsStillRunning() {
            // given
            CommunicationServicesEmailSender sender =
                    senderOn(FakeCommunicationServices.refusing("OperationIdAlreadyExists", "Running"));

            // when
            Throwable thrown = catchThrowable(() -> sender.send(EMAIL, NOTIFICATION_ID));

            // then
            assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("Running");
        }

        @Test
        @DisplayName("lets any other refusal through without reading an operation")
        void letsAnyOtherRefusalThrough() {
            // given
            FakeCommunicationServices service = FakeCommunicationServices.refusing("BadRequest", "Succeeded");
            CommunicationServicesEmailSender sender = senderOn(service);

            // when
            Throwable thrown = catchThrowable(() -> sender.send(EMAIL, NOTIFICATION_ID));

            // then
            assertThat(thrown).isInstanceOf(HttpResponseException.class);
            assertThat(service.reads()).isEmpty();
        }
    }

    private static CommunicationServicesEmailSender senderOn(FakeCommunicationServices service) {
        return new CommunicationServicesEmailSender(
                EmailConfiguration.clientBuilder(PROPERTIES, IDENTITY)
                        .httpClient(service)
                        .buildClient(),
                new EmailOperations(PROPERTIES, IDENTITY, service),
                PROPERTIES);
    }
}
