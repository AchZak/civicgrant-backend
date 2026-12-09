package be.achzak.civicgrant.servicebus;

import be.achzak.civicgrant.core.notification.application.port.out.NotificationPublisher;
import be.achzak.civicgrant.core.notification.domain.ApplicantNotification;
import com.azure.core.util.BinaryData;
import com.azure.messaging.servicebus.ServiceBusMessage;
import com.azure.messaging.servicebus.ServiceBusSenderClient;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class AzureServiceBusNotificationPublisher implements NotificationPublisher {

    private final ServiceBusSenderClient sender;
    private final JsonMapper json;

    @Override
    public void publish(ApplicantNotification notification) {
        byte[] body = json.writeValueAsBytes(NotificationMessage.from(notification));
        sender.sendMessage(new ServiceBusMessage(BinaryData.fromBytes(body))
                .setMessageId(notification.id().value().toString())
                .setContentType("application/json"));
    }
}
