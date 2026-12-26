package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import com.mariuszilinskas.streamix.web.constant.Headers;
import io.grpc.CallOptions;
import io.grpc.Channel;
import io.grpc.ClientCall;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.mariuszilinskas.streamix.catalog.StreamixService.ACCOUNTS_USER;
import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_IDENTITY;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrpcApiKeyClientInterceptorTest {

    private static final String CALLER_SERVICE = "auth-identity";
    private static final String API_KEY = "secret-key";

    private static final Metadata.Key<String> SERVICE_NAME_KEY = Metadata.Key.of(
            Headers.SERVICE_NAME_HEADER,
            Metadata.ASCII_STRING_MARSHALLER
    );
    private static final Metadata.Key<String> API_KEY_KEY = Metadata.Key.of(
            Headers.API_KEY_HEADER,
            Metadata.ASCII_STRING_MARSHALLER
    );

    @Mock
    private OutboundApiKeyService outboundApiKeyService;

    @Mock
    private Channel channel;

    @Mock
    @SuppressWarnings("rawtypes")
    private ClientCall clientCall;

    @Test
    @SuppressWarnings("unchecked")
    void addsServiceNameAndApiKeyToOutgoingMetadata() {
        // Arrange
        when(outboundApiKeyService.getApiKey(ACCOUNTS_USER)).thenReturn(API_KEY);
        when(outboundApiKeyService.caller()).thenReturn(AUTH_IDENTITY);
        when(channel.newCall(any(), any())).thenReturn(clientCall);

        var interceptor = new GrpcApiKeyClientInterceptor(ACCOUNTS_USER, outboundApiKeyService);

        MethodDescriptor<Object, Object> method = mock(MethodDescriptor.class);

        // Act
        var call = interceptor.interceptCall(method, CallOptions.DEFAULT, channel);

        Metadata headers = new Metadata();
        call.start(mock(ClientCall.Listener.class), headers);

        // Assert
        assertThat(headers.get(SERVICE_NAME_KEY)).isEqualTo(CALLER_SERVICE);
        assertThat(headers.get(API_KEY_KEY)).isEqualTo(API_KEY);
    }

    @Test
    @SuppressWarnings("unchecked")
    void replacesExistingMetadataKeys() {
        // Arrange
        when(outboundApiKeyService.getApiKey(ACCOUNTS_USER)).thenReturn(API_KEY);
        when(outboundApiKeyService.caller()).thenReturn(AUTH_IDENTITY);
        when(channel.newCall(any(), any())).thenReturn(clientCall);

        var interceptor = new GrpcApiKeyClientInterceptor(ACCOUNTS_USER, outboundApiKeyService);

        MethodDescriptor<Object, Object> method = mock(MethodDescriptor.class);

        // Act
        var call = interceptor.interceptCall(method, CallOptions.DEFAULT, channel);

        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, "stale-service");
        headers.put(API_KEY_KEY, "stale-key");
        call.start(mock(ClientCall.Listener.class), headers);

        // Assert
        assertThat(headers.getAll(SERVICE_NAME_KEY)).containsExactly(CALLER_SERVICE);
        assertThat(headers.getAll(API_KEY_KEY)).containsExactly(API_KEY);
    }

    @Test
    void rejectsMissingTargetKeyBeforeFirstCall() {
        // Arrange
        when(outboundApiKeyService.getApiKey(ACCOUNTS_USER)).thenThrow(
                new IllegalStateException("Missing account key")
        );

        // Act & Assert
        assertThatThrownBy(() -> new GrpcApiKeyClientInterceptor(ACCOUNTS_USER, outboundApiKeyService)).isInstanceOf(
                IllegalStateException.class
        );
    }
}
