package be.achzak.civicgrant.notifier.delivery;

import java.util.Optional;

public interface RecipientDirectory {

    // Empty when the user is gone or has no address. Throws when the directory can't answer now.
    Optional<String> addressOf(String objectId);
}
