package be.achzak.civicgrant.notifier.email;

import com.azure.core.http.HttpClient;
import com.azure.core.http.HttpHeaderName;
import com.azure.core.http.HttpHeaders;
import com.azure.core.http.HttpMethod;
import com.azure.core.http.HttpRequest;
import com.azure.core.http.HttpResponse;
import java.nio.ByteBuffer;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.jspecify.annotations.Nullable;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

// Answers like the Email REST API: 202 with an Operation-Location on the send, then the operation's status.
// A refusing service answers the send with 400 and an error code, as it does for an Operation-Id already used.
class FakeCommunicationServices implements HttpClient {

    private final String operationStatus;
    private final @Nullable String refusal;
    private final List<HttpRequest> sends = new CopyOnWriteArrayList<>();
    private final List<HttpRequest> reads = new CopyOnWriteArrayList<>();

    FakeCommunicationServices(String finalStatus) {
        this(finalStatus, null);
    }

    private FakeCommunicationServices(String operationStatus, @Nullable String refusal) {
        this.operationStatus = operationStatus;
        this.refusal = refusal;
    }

    static FakeCommunicationServices refusing(String errorCode, String earlierOperationStatus) {
        return new FakeCommunicationServices(earlierOperationStatus, errorCode);
    }

    List<HttpRequest> sends() {
        return sends;
    }

    List<HttpRequest> reads() {
        return reads;
    }

    @Override
    public Mono<HttpResponse> send(HttpRequest request) {
        if (request.getHttpMethod() == HttpMethod.POST) {
            sends.add(request);
            if (refusal != null) {
                return Mono.just(new Response(
                        request,
                        400,
                        new HttpHeaders(),
                        "{\"error\":{\"code\":\"" + refusal + "\",\"message\":\"\"}}"));
            }
            HttpHeaders headers = new HttpHeaders()
                    .set(
                            HttpHeaderName.fromString("Operation-Location"),
                            "https://civicgrant-test.communication.azure.com/emails/operations/op-1?api-version=2023-03-31")
                    .set(HttpHeaderName.RETRY_AFTER, "0");
            return Mono.just(new Response(request, 202, headers, "{\"id\":\"op-1\",\"status\":\"Running\"}"));
        }
        reads.add(request);
        return Mono.just(new Response(
                request, 200, new HttpHeaders(), "{\"id\":\"op-1\",\"status\":\"" + operationStatus + "\"}"));
    }

    private static final class Response extends HttpResponse {

        private final int status;
        private final HttpHeaders headers;
        private final byte[] body;

        private Response(HttpRequest request, int status, HttpHeaders headers, String body) {
            super(request);
            this.status = status;
            this.headers = headers.set(HttpHeaderName.CONTENT_TYPE, "application/json");
            this.body = body.getBytes(StandardCharsets.UTF_8);
        }

        @Override
        public int getStatusCode() {
            return status;
        }

        @Override
        @Deprecated
        public String getHeaderValue(String name) {
            return headers.getValue(HttpHeaderName.fromString(name));
        }

        @Override
        public HttpHeaders getHeaders() {
            return headers;
        }

        @Override
        public Flux<ByteBuffer> getBody() {
            return Flux.just(ByteBuffer.wrap(body));
        }

        @Override
        public Mono<byte[]> getBodyAsByteArray() {
            return Mono.just(body);
        }

        @Override
        public Mono<String> getBodyAsString() {
            return Mono.just(new String(body, StandardCharsets.UTF_8));
        }

        @Override
        public Mono<String> getBodyAsString(Charset charset) {
            return Mono.just(new String(body, charset));
        }
    }
}
