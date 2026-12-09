package be.achzak.civicgrant.notifier.delivery;

import static org.assertj.core.api.Assertions.assertThat;

import be.achzak.civicgrant.notifier.delivery.NotificationMessage.Kind;
import be.achzak.civicgrant.notifier.delivery.NotificationMessage.Language;
import java.net.URI;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

@DisplayName("E-mail templates")
class EmailTemplatesTest {

    private static final UUID APPLICATION = UUID.fromString("9a8b7c6d-5e4f-4a3b-8c2d-1e0f9a8b7c6d");

    private final EmailTemplates templates =
            new EmailTemplates(new DeliveryProperties(URI.create("https://civicgrant.test/")));

    @ParameterizedTest(name = "{0} in {1}")
    @MethodSource("everyKindInEveryLanguage")
    @DisplayName("writes every kind in Dutch and French, with the reference and the link")
    void writesEveryKindInBothLanguages(Kind kind, Language language) {
        // when
        Email email = templates.emailFor(aNotification(kind, language), "aanvrager@example.org");

        // then
        assertThat(email.subject()).contains("CG-2026-000042");
        assertThat(email.body())
                .contains("CG-2026-000042", "https://civicgrant.test/applications/" + APPLICATION)
                .doesNotContain("{", "}");
    }

    @Test
    @DisplayName("writes a received application in Dutch to the given address")
    void writesAReceivedApplicationInDutch() {
        // when
        Email email =
                templates.emailFor(aNotification(Kind.APPLICATION_RECEIVED, Language.NL), "aanvrager@example.org");

        // then
        assertThat(email.to()).isEqualTo("aanvrager@example.org");
        assertThat(email.subject()).isEqualTo("Uw aanvraag CG-2026-000042 is ontvangen");
    }

    static Stream<Arguments> everyKindInEveryLanguage() {
        return Arrays.stream(Kind.values())
                .flatMap(kind -> Arrays.stream(Language.values()).map(language -> Arguments.of(kind, language)));
    }

    private static NotificationMessage aNotification(Kind kind, Language language) {
        return new NotificationMessage(
                kind,
                APPLICATION,
                "CG-2026-000042",
                "5d7e1c2a-3b4f-4e6d-9a8b-0c1d2e3f4a5b",
                language,
                Instant.parse("2026-12-08T09:30:00Z"));
    }
}
