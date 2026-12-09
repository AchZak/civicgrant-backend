package be.achzak.civicgrant.notifier.email;

import be.achzak.civicgrant.notifier.delivery.Email;
import be.achzak.civicgrant.notifier.delivery.EmailRejectedException;
import be.achzak.civicgrant.notifier.delivery.EmailSender;
import com.azure.communication.email.EmailClient;
import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendResult;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.core.util.polling.PollResponse;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CommunicationServicesEmailSender implements EmailSender {

    // Well inside the message lock, which the processor renews anyway.
    private static final Duration PATIENCE = Duration.ofMinutes(2);

    private final EmailClient client;
    private final EmailProperties properties;

    @Override
    public void send(Email email, UUID operationId) {
        EmailMessage message = new EmailMessage()
                .setSenderAddress(properties.senderAddress())
                .setToRecipients(email.to())
                .setSubject(email.subject())
                .setBodyPlainText(email.body());
        PollResponse<EmailSendResult> sent = client.beginSend(message, OperationIdPolicy.contextFor(operationId))
                .waitForCompletion(PATIENCE);
        if (sent.getStatus() != LongRunningOperationStatus.SUCCESSFULLY_COMPLETED) {
            throw new EmailRejectedException(
                    "Communication Services ended operation " + operationId + " as " + sent.getStatus());
        }
    }
}
