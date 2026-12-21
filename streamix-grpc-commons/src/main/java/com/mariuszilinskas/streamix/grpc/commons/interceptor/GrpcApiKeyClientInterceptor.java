package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.ClientInterceptor;
import io.grpc.ForwardingClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;

import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.API_KEY_KEY;
import static com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcMetadataKeys.SERVICE_NAME_KEY;

public final class GrpcApiKeyClientInterceptor implements ClientInterceptor {

    private final StreamixService targetService;
    private final OutboundApiKeyService outboundApiKeyService;

    public GrpcApiKeyClientInterceptor(
            StreamixService targetService,
            OutboundApiKeyService outboundApiKeyService
    ) {
        this.targetService = targetService;
        this.outboundApiKeyService = outboundApiKeyService;
        outboundApiKeyService.getApiKey(targetService);
    }

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> method,
            CallOptions callOptions,
            Channel next
    ) {
        var call = next.newCall(method, callOptions);
        return new ForwardingClientCall.SimpleForwardingClientCall<>(call) {
            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                String caller = outboundApiKeyService.caller().id();
                String apiKey = outboundApiKeyService.getApiKey(targetService);

                headers.discardAll(SERVICE_NAME_KEY);
                headers.discardAll(API_KEY_KEY);
                headers.put(SERVICE_NAME_KEY, caller);
                headers.put(API_KEY_KEY, apiKey);

                super.start(responseListener, headers);
            }
        };
    }
}
