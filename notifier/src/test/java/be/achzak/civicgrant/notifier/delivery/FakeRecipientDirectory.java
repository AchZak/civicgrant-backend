package be.achzak.civicgrant.notifier.delivery;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class FakeRecipientDirectory implements RecipientDirectory {

    private final Map<String, String> addresses = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> failuresLeft = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> lookups = new ConcurrentHashMap<>();

    public FakeRecipientDirectory withAddress(String objectId, String address) {
        addresses.put(objectId, address);
        return this;
    }

    public FakeRecipientDirectory failingFirst(int times, String objectId) {
        failuresLeft.put(objectId, new AtomicInteger(times));
        return this;
    }

    public int lookupsOf(String objectId) {
        return lookups.getOrDefault(objectId, new AtomicInteger()).get();
    }

    @Override
    public Optional<String> addressOf(String objectId) {
        lookups.computeIfAbsent(objectId, id -> new AtomicInteger()).incrementAndGet();
        AtomicInteger failures = failuresLeft.get(objectId);
        if (failures != null && failures.getAndDecrement() > 0) {
            throw new IllegalStateException("Microsoft Graph answered 503 SERVICE_UNAVAILABLE");
        }
        return Optional.ofNullable(addresses.get(objectId));
    }
}
