package be.achzak.civicgrant.notifier.servicebus;

import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome;
import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome.Delivered;
import be.achzak.civicgrant.notifier.delivery.DeliveryOutcome.Undeliverable;
import be.achzak.civicgrant.notifier.delivery.NotificationDelivery;
import com.azure.core.credential.TokenCredential;
import com.azure.messaging.servicebus.ServiceBusClientBuilder;
import com.azure.messaging.servicebus.ServiceBusErrorContext;
import com.azure.messaging.servicebus.ServiceBusProcessorClient;
import com.azure.messaging.servicebus.ServiceBusReceivedMessage;
import com.azure.messaging.servicebus.ServiceBusReceivedMessageContext;
import com.azure.messaging.servicebus.models.DeadLetterOptions;
import com.azure.messaging.servicebus.models.ServiceBusReceiveMode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;

// Peek-lock: a message leaves the queue only once it's settled. An exception abandons it, so Service Bus
// delivers it again, up to the queue's MaxDeliveryCount (10) before it's dead-lettered.
@Component
@EnableConfigurationProperties(ServiceBusProperties.class)
class NotificationProcessor implements SmartLifecycle {

    private static final Logger LOG = LoggerFactory.getLogger(NotificationProcessor.class);

    private final NotificationDelivery delivery;
    private final ServiceBusProcessorClient processor;

    NotificationProcessor(
            NotificationDelivery delivery, ServiceBusProperties properties, TokenCredential notifierIdentity) {
        this.delivery = delivery;
        this.processor = clientFor(properties, notifierIdentity)
                .processor()
                .queueName(properties.queue())
                .receiveMode(ServiceBusReceiveMode.PEEK_LOCK)
                .disableAutoComplete()
                .maxConcurrentCalls(1)
                .processMessage(this::process)
                .processError(NotificationProcessor::logError)
                .buildProcessorClient();
    }

    void process(ServiceBusReceivedMessageContext context) {
        ServiceBusReceivedMessage message = context.getMessage();
        DeliveryOutcome outcome;
        try {
            outcome = delivery.deliver(message.getMessageId(), message.getBody().toBytes());
        } catch (RuntimeException failure) {
            LOG.warn(
                    "Notification {} not sent, delivery {}: retrying",
                    message.getMessageId(),
                    message.getDeliveryCount(),
                    failure);
            context.abandon();
            return;
        }
        switch (outcome) {
            case Delivered _ -> context.complete();
            case Undeliverable(String reason, String description) -> {
                LOG.warn("Notification {} dead-lettered: {}: {}", message.getMessageId(), reason, description);
                context.deadLetter(
                        new DeadLetterOptions().setDeadLetterReason(reason).setDeadLetterErrorDescription(description));
            }
        }
    }

    private static void logError(ServiceBusErrorContext error) {
        LOG.error("Service Bus error on {} ({})", error.getEntityPath(), error.getErrorSource(), error.getException());
    }

    private static ServiceBusClientBuilder clientFor(ServiceBusProperties properties, TokenCredential identity) {
        if (properties.usesEmulator()) {
            return new ServiceBusClientBuilder().connectionString(properties.connectionString());
        }
        return new ServiceBusClientBuilder()
                .fullyQualifiedNamespace(properties.namespace())
                .credential(identity);
    }

    @Override
    public void start() {
        processor.start();
    }

    @Override
    public void stop() {
        processor.close();
    }

    @Override
    public boolean isRunning() {
        return processor.isRunning();
    }
}
