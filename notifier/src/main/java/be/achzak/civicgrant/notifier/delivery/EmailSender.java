package be.achzak.civicgrant.notifier.delivery;

import java.util.UUID;

public interface EmailSender {

    // The same operation id means the same e-mail. Throws EmailRejectedException when it can never be sent.
    void send(Email email, UUID operationId);
}
