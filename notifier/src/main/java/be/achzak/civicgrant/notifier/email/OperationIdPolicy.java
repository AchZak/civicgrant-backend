package be.achzak.civicgrant.notifier.email;

import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpPipelineCallContext;
import com.azure.core.http.HttpPipelineNextPolicy;
import com.azure.core.http.HttpPipelineNextSyncPolicy;
import com.azure.core.http.HttpResponse;
import com.azure.core.http.policy.HttpPipelinePolicy;
import com.azure.core.util.Context;
import java.util.UUID;
import reactor.core.publisher.Mono;

// The Email SDK 1.2.1 always sends a null Operation-Id (EmailAsyncClient.beginSend): this sets ours on the send.
final class OperationIdPolicy implements HttpPipelinePolicy {

    private static final String KEY = "civicgrant-operation-id";
    private static final HttpHeaderName OPERATION_ID = HttpHeaderName.fromString("Operation-Id");

    static Context contextFor(UUID operationId) {
        return new Context(KEY, operationId.toString());
    }

    @Override
    public Mono<HttpResponse> process(HttpPipelineCallContext context, HttpPipelineNextPolicy next) {
        setOperationId(context);
        return next.process();
    }

    @Override
    public HttpResponse processSync(HttpPipelineCallContext context, HttpPipelineNextSyncPolicy next) {
        setOperationId(context);
        return next.processSync();
    }

    private static void setOperationId(HttpPipelineCallContext context) {
        if (context.getHttpRequest().getHttpMethod() == HttpMethod.POST) {
            context.getData(KEY).ifPresent(id -> context.getHttpRequest().setHeader(OPERATION_ID, id.toString()));
        }
    }
}
