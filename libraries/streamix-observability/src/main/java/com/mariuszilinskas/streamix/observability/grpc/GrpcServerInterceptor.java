package com.mariuszilinskas.streamix.observability.grpc;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import com.mariuszilinskas.streamix.observability.context.LogContextManager;
import io.grpc.ForwardingServerCall;
import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.slf4j.MDC;

import java.util.Map;

import static com.mariuszilinskas.streamix.observability.grpc.GrpcMetadataKeys.*;

@RequiredArgsConstructor
public final class GrpcServerInterceptor implements ServerInterceptor {

    private final String serviceName;
    private final String environment;

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata inboundHeaders,
            ServerCallHandler<ReqT, RespT> next
    ) {
        String correlationId = LogContextManager.resolveCorrelationId(
                inboundHeaders.get(CORRELATION_ID_KEY)
        );
        String userId = inboundHeaders.get(USER_ID_KEY);
        var wrappedCall = new ForwardingServerCall.SimpleForwardingServerCall<>(call) {
            @Override
            public void sendHeaders(Metadata responseHeaders) {
                responseHeaders.put(CORRELATION_ID_KEY, correlationId);
                super.sendHeaders(responseHeaders);
            }
        };

        // gRPC may dispatch successive callbacks for one call on different pool threads.
        ServerCall.Listener<ReqT> listener;
        var previous = MDC.getCopyOfContextMap();
        try {
            populateLogContext(correlationId, userId);
            listener = next.startCall(wrappedCall, inboundHeaders);
        } finally {
            restoreContext(previous);
        }

        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<>(listener) {
            private void invoke(Runnable action) {
                var saved = MDC.getCopyOfContextMap();
                try {
                    populateLogContext(correlationId, userId);
                    action.run();
                } finally {
                    restoreContext(saved);
                }
            }

            @Override
            public void onMessage(ReqT message) {
                invoke(() -> super.onMessage(message));
            }

            @Override
            public void onHalfClose() {
                invoke(super::onHalfClose);
            }

            @Override
            public void onReady() {
                invoke(super::onReady);
            }

            @Override
            public void onComplete() {
                invoke(super::onComplete);
            }

            @Override
            public void onCancel() {
                invoke(super::onCancel);
            }
        };
    }

    private void populateLogContext(String correlationId, @Nullable String userId) {
        LogContextManager.put(LogContext.MDC_CORRELATION_ID, correlationId);
        MDC.remove(LogContext.MDC_USER_ID);
        LogContextManager.put(LogContext.MDC_USER_ID, userId);
        LogContextManager.put(LogContext.MDC_SERVICE, serviceName);
        LogContextManager.put(LogContext.MDC_ENVIRONMENT, environment);
    }

    private static void restoreContext(@Nullable Map<String, String> previousContext) {
        MDC.clear();
        if (previousContext != null) {
            MDC.setContextMap(previousContext);
        }
    }
}
