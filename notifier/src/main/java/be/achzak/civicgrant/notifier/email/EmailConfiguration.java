package be.achzak.civicgrant.notifier.email;

import com.azure.communication.email.EmailClient;
import com.azure.communication.email.EmailClientBuilder;
import com.azure.core.credential.TokenCredential;
import com.azure.core.http.HttpClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(EmailProperties.class)
class EmailConfiguration {

    @Bean
    EmailClient emailClient(EmailProperties properties, TokenCredential notifierIdentity) {
        return clientBuilder(properties, notifierIdentity).buildClient();
    }

    @Bean
    EmailOperations emailOperations(EmailProperties properties, TokenCredential notifierIdentity) {
        return new EmailOperations(properties, notifierIdentity, HttpClient.createDefault());
    }

    static EmailClientBuilder clientBuilder(EmailProperties properties, TokenCredential identity) {
        return new EmailClientBuilder()
                .endpoint(properties.endpoint())
                .credential(identity)
                .addPolicy(new OperationIdPolicy());
    }
}
