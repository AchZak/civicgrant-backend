package be.achzak.civicgrant.notifier.delivery;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class RecordingEmailSender implements EmailSender {

    private final List<SentEmail> sent = new CopyOnWriteArrayList<>();
    private final Set<String> rejectedAddresses = ConcurrentHashMap.newKeySet();

    public RecordingEmailSender rejecting(String address) {
        rejectedAddresses.add(address);
        return this;
    }

    public List<SentEmail> sentWith(UUID operationId) {
        return sent.stream()
                .filter(email -> email.operationId().equals(operationId))
                .toList();
    }

    @Override
    public void send(Email email, UUID operationId) {
        if (rejectedAddresses.contains(email.to())) {
            throw new EmailRejectedException("Communication Services ended operation " + operationId + " as FAILED");
        }
        sent.add(new SentEmail(email, operationId));
    }

    public record SentEmail(Email email, UUID operationId) {}
}
