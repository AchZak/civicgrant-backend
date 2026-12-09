package be.achzak.civicgrant.notifier.delivery;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;

// The one place in the backend that writes Dutch and French: the e-mail is a channel to the applicant, like the
// frontend.
@Component
@EnableConfigurationProperties(DeliveryProperties.class)
@RequiredArgsConstructor
class EmailTemplates {

    private static final ResourceBundle.Control NO_FALLBACK =
            ResourceBundle.Control.getNoFallbackControl(ResourceBundle.Control.FORMAT_PROPERTIES);

    private final DeliveryProperties properties;

    Email emailFor(NotificationMessage notification, String address) {
        Locale locale = Locale.of(notification.language().name().toLowerCase(Locale.ROOT));
        ResourceBundle texts = ResourceBundle.getBundle("email", locale, NO_FALLBACK);
        Object[] arguments = {
            notification.applicationReference(), properties.applicationPage(notification.applicationId())
        };
        String key = notification.kind().name();
        return new Email(
                address,
                new MessageFormat(texts.getString(key + ".subject"), locale).format(arguments),
                new MessageFormat(texts.getString(key + ".body"), locale).format(arguments));
    }
}
