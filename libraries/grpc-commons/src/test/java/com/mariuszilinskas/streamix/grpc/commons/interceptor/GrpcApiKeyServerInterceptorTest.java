package com.mariuszilinskas.streamix.grpc.commons.interceptor;

import com.mariuszilinskas.streamix.security.service.InboundApiKeyService;
import com.mariuszilinskas.streamix.web.constant.Headers;
import io.grpc.Metadata;
import io.grpc.MethodDescriptor;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrpcApiKeyServerInterceptorTest {

    private static final String SERVICE_NAME = "accounts-session";
    private static final String API_KEY = "secret-key";

    private static final Metadata.Key<String> SERVICE_NAME_KEY = Metadata.Key.of(
            Headers.SERVICE_NAME_HEADER,
            Metadata.ASCII_STRING_MARSHALLER);
    private static final Metadata.Key<String> API_KEY_KEY = Metadata.Key.of(
            Headers.API_KEY_HEADER,
            Metadata.ASCII_STRING_MARSHALLER);

    @Mock
    private InboundApiKeyService inboundApiKeyService;

    @Mock
    private ServerCall<Object, Object> serverCall;

    @Mock
    private ServerCallHandler<Object, Object> next;

    @Mock
    private ServerCall.Listener<Object> listener;

    @Mock
    private MethodDescriptor.Marshaller<Object> marshaller;

    private GrpcApiKeyServerInterceptor interceptor;

    @Test
    void rejectsDuplicateKeysEvenWhenLastKeyIsValid() {
        // Arrange
        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, SERVICE_NAME);
        headers.put(API_KEY_KEY, "wrong-key");
        headers.put(API_KEY_KEY, API_KEY);

        // Act
        interceptor.interceptCall(serverCall, headers, next);

        // Assert
        verify(inboundApiKeyService).isValidApiKey(SERVICE_NAME, null);
        verify(next, never()).startCall(any(), any());
    }

    @Test
    void rejectsUnresolvedConfigurationValues() {
        // Arrange
        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, SERVICE_NAME);
        headers.put(API_KEY_KEY, "${UNCONFIGURED_KEY}");

        // Act
        interceptor.interceptCall(serverCall, headers, next);

        // Assert
        verify(serverCall).close(any(), any());
        verify(next, never()).startCall(any(), any());
    }

    @BeforeEach
    void setUp() {
        interceptor = new GrpcApiKeyServerInterceptor(inboundApiKeyService, Map.of("test/Read", Set.of(SERVICE_NAME)));
    }

    @Test
    void allowsCallWhenCredentialsAreValid() {
        // Arrange
        when(inboundApiKeyService.isValidApiKey(SERVICE_NAME, API_KEY)).thenReturn(true);
        when(serverCall.getMethodDescriptor()).thenReturn(
                MethodDescriptor.newBuilder()
                        .setFullMethodName("test/Read")
                        .setType(MethodDescriptor.MethodType.UNARY)
                        .setRequestMarshaller(marshaller)
                        .setResponseMarshaller(marshaller)
                        .build());
        when(next.startCall(any(), any())).thenReturn(listener);

        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, SERVICE_NAME);
        headers.put(API_KEY_KEY, API_KEY);

        // Act
        ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, next);

        // Assert
        verify(next).startCall(serverCall, headers);
        assertThat(result).isSameAs(listener);
    }

    @Test
    void rejectsCallWithUnauthenticatedWhenCredentialsAreInvalid() {
        // Arrange
        when(inboundApiKeyService.isValidApiKey(SERVICE_NAME, "wrong-key")).thenReturn(false);

        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, SERVICE_NAME);
        headers.put(API_KEY_KEY, "wrong-key");

        // Act
        interceptor.interceptCall(serverCall, headers, next);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Status> statusCaptor = ArgumentCaptor.forClass(Status.class);

        // Assert
        verify(serverCall).close(statusCaptor.capture(), any());
        assertThat(statusCaptor.getValue().getCode()).isEqualTo(Status.Code.UNAUTHENTICATED);
        verify(next, never()).startCall(any(), any());
    }

    @Test
    void rejectsCallWhenHeadersAreMissing() {
        // Arrange
        when(inboundApiKeyService.isValidApiKey(null, null)).thenReturn(false);

        // Act
        interceptor.interceptCall(serverCall, new Metadata(), next);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Status> statusCaptor = ArgumentCaptor.forClass(Status.class);

        // Assert
        verify(serverCall).close(statusCaptor.capture(), any());
        assertThat(statusCaptor.getValue().getCode()).isEqualTo(Status.Code.UNAUTHENTICATED);
        verify(next, never()).startCall(any(), any());
    }

    @Test
    void returnsNoOpListenerOnRejection() {
        // Arrange
        when(inboundApiKeyService.isValidApiKey(SERVICE_NAME, "wrong-key")).thenReturn(false);

        Metadata headers = new Metadata();
        headers.put(SERVICE_NAME_KEY, SERVICE_NAME);
        headers.put(API_KEY_KEY, "wrong-key");

        // Act
        ServerCall.Listener<Object> result = interceptor.interceptCall(serverCall, headers, next);

        // Assert
        assertThat(result).isNotNull().isNotSameAs(listener);
    }

}
