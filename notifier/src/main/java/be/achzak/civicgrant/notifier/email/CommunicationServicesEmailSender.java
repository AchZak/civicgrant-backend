package be.achzak.civicgrant.notifier.email;

import be.achzak.civicgrant.notifier.delivery.Email;
import be.achzak.civicgrant.notifier.delivery.EmailRejectedException;
import be.achzak.civicgrant.notifier.delivery.EmailSender;
import com.azure.communication.email.EmailClient;
import com.azure.communication.email.models.EmailMessage;
import com.azure.communication.email.models.EmailSendResult;
import com.azure.core.exception.HttpResponseException;
import com.azure.core.util.polling.LongRunningOperationStatus;
import com.azure.core.util.polling.PollResponse;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class CommunicationServicesEmailSender implements EmailSender {

    private static final Logger LOG = LoggerFactory.getLogger(CommunicationServicesEmailSender.class);

    // Well inside the message lock, which the processor renews anyway.
    private static final Duration PATIENCE = Duration.ofMinutes(2);

    private final EmailClient client;
    private final EmailOperations operations;
    private final EmailProperties properties;

    @Override
    public void send(Email email, UUID operationId) {
        EmailMessage message = new EmailMessage()
                .setSenderAddress(properties.senderAddress())
                .setToRecipients(email.to())
                .setSubject(email.subject())
                .setBodyPlainText(email.body());
        try {
            PollResponse<EmailSendResult> sent = client.beginSend(message, OperationIdPolicy.contextFor(operationId))
                    .waitForCompletion(PATIENCE);
            if (sent.getStatus() != LongRunningOperationStatus.SUCCESSFULLY_COMPLETED) {
                throw rejected(operationId, sent.getStatus().toString());
            }
        } catch (HttpResponseException refused) {
            if (!isOperationIdAlreadyUsed(refused)) {
                throw refused;
            }
            settleEarlierOperation(operationId);
        }
    }

    // A redelivered message: Communication Services won't send twice, so the earlier send's outcome is this one's.
    private void settleEarlierOperation(UUID operationId) {
        String status = operations.statusOf(operationId);
        LOG.info("Operation {} was already used: the earlier send is {}", operationId, status);
        switch (status) {
            case "Succeeded" -> {}
            case "Failed", "Canceled" -> throw rejected(operationId, status);
            default -> throw new IllegalStateException("Operation " + operationId + " is still " + status);
        }
    }

    // The SDK's error type is internal and drops the code when serialized; azure-core's message keeps the body.
    private static boolean isOperationIdAlreadyUsed(HttpResponseException refused) {
        return refused.getResponse().getStatusCode() == 400
                && String.valueOf(refused.getMessage()).contains("\"OperationIdAlreadyExists\"");
    }

    private static EmailRejectedException rejected(UUID operationId, String status) {
        return new EmailRejectedException("Communication Services ended operation " + operationId + " as " + status);
    }
}
