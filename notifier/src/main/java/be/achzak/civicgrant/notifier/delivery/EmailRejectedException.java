package be.achzak.civicgrant.notifier.delivery;

public class EmailRejectedException extends RuntimeException {

    public EmailRejectedException(String message) {
        super(message);
    }
}
