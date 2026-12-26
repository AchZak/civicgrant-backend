package be.achzak.civicgrant.notifier.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome.Delivered;
import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome.Undeliverable;
import be.achzak.civicgrant.notifier.delivery.RecordingEmailSender.SentEmail;
import java.io.IOException;
import java.io.Reader;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.stream.Stream;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Named;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.yaml.snakeyaml.Yaml;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@DisplayName("Notification delivery")
class NotificationDeliveryTest {

    // Surefire runs in the module's folder; the contract lives next to openapi.yaml.
    private static final Path CONTRACT = Path.of("../api/src/main/openapi/asyncapi.yaml");
    private static final UUID NOTIFICATION_ID = UUID.fromString("3f0c2a4e-8d1b-4c7a-9e55-1b2c3d4e5f60");
    private static final String APPLICANT = "5d7e1c2a-3b4f-4e6d-9a8b-0c1d2e3f4a5b";
    private static final String ADDRESS = "vzw.de.buurt@example.org";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private final FakeRecipientDirectory directory = new FakeRecipientDirectory();
    private final RecordingEmailSender emails = new RecordingEmailSender();
    private final NotificationDelivery delivery = new NotificationDelivery(
            JSON, directory, emails, new EmailTemplates(new DeliveryProperties(URI.create("https://civicgrant.test"))));

    @Test
    @DisplayName("e-mails the contract's example to the applicant, in its language, under the notification's id")
    void emailsTheContractsExampleToTheApplicant() throws IOException {
        // given
        directory.withAddress(APPLICANT, ADDRESS);
        byte[] example = theContractsExample();

        // when
        DeliveryOutcome outcome = delivery.deliver(NOTIFICATION_ID.toString(), example);

        // then
        assertThat(outcome).isEqualTo(new Delivered());
        assertThat(emails.sentWith(NOTIFICATION_ID))
                .singleElement()
                .extracting(SentEmail::email)
                .satisfies(email -> {
                    assertThat(email.to()).isEqualTo(ADDRESS);
                    assertThat(email.subject()).isEqualTo("Une décision a été prise sur votre demande CG-2026-000042");
                    assertThat(email.body())
                            .contains("https://civicgrant.test/applications/9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d")
                            .doesNotContain("{");
                });
    }

    @Test
    @DisplayName("reads every kind and language the contract names, and no other")
    void readsExactlyTheContractsKindsAndLanguages() throws IOException {
        // when
        JsonNode properties = contractAt("/components/schemas/ApplicantNotification/properties");

        // then
        assertThat(NotificationMessage.Kind.values())
                .extracting(Enum::name)
                .containsExactlyInAnyOrder(JSON.treeToValue(properties.at("/kind/enum"), String[].class));
        assertThat(NotificationMessage.Language.values())
                .extracting(Enum::name)
                .containsExactlyInAnyOrder(JSON.treeToValue(properties.at("/language/enum"), String[].class));
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("malformedMessages")
    @DisplayName("dead-letters what isn't a notification as the contract describes it")
    void deadLettersWhatIsNotANotification(@Nullable String messageId, String body) {
        // given
        directory.withAddress(APPLICANT, ADDRESS);

        // when
        DeliveryOutcome outcome = delivery.deliver(messageId, body.getBytes(StandardCharsets.UTF_8));

        // then
        assertThat(outcome)
                .isInstanceOfSatisfying(
                        Undeliverable.class,
                        undeliverable -> assertThat(undeliverable.reason()).isEqualTo("MalformedMessage"));
        assertThat(emails.sentWith(NOTIFICATION_ID)).isEmpty();
    }

    @Test
    @DisplayName("dead-letters at once when the applicant has no address, without sending")
    void deadLettersWhenTheApplicantHasNoAddress() throws IOException {
        // when
        DeliveryOutcome outcome = delivery.deliver(NOTIFICATION_ID.toString(), theContractsExample());

        // then
        assertThat(outcome)
                .isInstanceOfSatisfying(
                        Undeliverable.class,
                        undeliverable -> assertThat(undeliverable.reason()).isEqualTo("NoEmailAddress"));
        assertThat(emails.sentWith(NOTIFICATION_ID)).isEmpty();
    }

    @Test
    @DisplayName("dead-letters an e-mail Communication Services rejects")
    void deadLettersAnEmailCommunicationServicesRejects() throws IOException {
        // given
        directory.withAddress(APPLICANT, ADDRESS);
        emails.rejecting(ADDRESS);

        // when
        DeliveryOutcome outcome = delivery.deliver(NOTIFICATION_ID.toString(), theContractsExample());

        // then
        assertThat(outcome)
                .isInstanceOfSatisfying(
                        Undeliverable.class,
                        undeliverable -> assertThat(undeliverable.reason()).isEqualTo("EmailRejected"));
    }

    @Test
    @DisplayName("lets a directory that can't answer now fail the delivery, so the message is tried again")
    void letsADirectoryFailureThrough() throws IOException {
        // given
        directory.withAddress(APPLICANT, ADDRESS).failingFirst(1, APPLICANT);
        byte[] example = theContractsExample();

        // when
        Throwable thrown = catchThrowable(() -> delivery.deliver(NOTIFICATION_ID.toString(), example));

        // then
        assertThat(thrown).isInstanceOf(IllegalStateException.class);
        assertThat(emails.sentWith(NOTIFICATION_ID)).isEmpty();
    }

    static Stream<Arguments> malformedMessages() throws IOException {
        String example = new String(theContractsExample(), StandardCharsets.UTF_8);
        String id = NOTIFICATION_ID.toString();
        return Stream.of(
                Arguments.of(Named.of("a body that isn't json", id), "Uw aanvraag is ontvangen"),
                Arguments.of(
                        Named.of("a body without the applicant", id),
                        example.replaceAll("\"applicantOid\":\"[^\"]*\",?", "")),
                Arguments.of(
                        Named.of("a kind the contract doesn't name", id),
                        example.replace("DECISION_AVAILABLE", "APPLICATION_WITHDRAWN")),
                Arguments.of(Named.of("a message id that isn't a uuid", "91979a081f674590ad316128fc8dc420"), example),
                Arguments.of(Named.of("no message id", null), example));
    }

    private static byte[] theContractsExample() throws IOException {
        return JSON.writeValueAsBytes(contractAt("/components/messages/ApplicantNotification/examples/0/payload"));
    }

    private static JsonNode contractAt(String pointer) throws IOException {
        try (Reader contract = Files.newBufferedReader(CONTRACT)) {
            JsonNode document = JSON.valueToTree(new Yaml().load(contract));
            return document.at(pointer);
        }
    }
}
