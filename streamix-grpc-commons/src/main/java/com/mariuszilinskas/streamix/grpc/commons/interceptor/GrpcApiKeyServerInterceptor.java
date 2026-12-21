package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;

import java.util.Map;
import java.util.Set;

import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.API_KEY_KEY;
import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.SERVICE_NAME_KEY;

@Order(1)
@RequiredArgsConstructor
public final class GrpcApiKeyServerInterceptor implements ServerInterceptor {

    private final InboundApiKeyService inboundApiKeyService;
    private final Map<String, Set<String>> callersByMethod;

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next
    ) {
        String callerServiceName = singleValue(headers, SERVICE_NAME_KEY);
        String apiKey = singleValue(headers, API_KEY_KEY);

        if ((apiKey != null && apiKey.startsWith("${"))
                || !inboundApiKeyService.isValidApiKey(callerServiceName, apiKey)) {
            call.close(
                    Status.UNAUTHENTICATED.withDescription("Invalid or missing gRPC credentials"),
                    new Metadata()
            );
            return new ServerCall.Listener<>() {};
        }

        String method = call.getMethodDescriptor().getFullMethodName();
        if (!callersByMethod.getOrDefault(method, Set.of()).contains(callerServiceName)) {
            call.close(Status.PERMISSION_DENIED, new Metadata());
            return new ServerCall.Listener<>() {};
        }

        return next.startCall(call, headers);
    }

    private static String singleValue(Metadata headers, Metadata.Key<String> key) {
        var values = headers.getAll(key);
        if (values == null) {
            return null;
        }
        var iterator = values.iterator();
        String value = iterator.next();
        return iterator.hasNext() ? null : value;
    }

}
