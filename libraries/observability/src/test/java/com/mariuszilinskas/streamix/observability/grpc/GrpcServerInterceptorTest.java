package com.mariuszilinskas.streamix.observability.grpc;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import com.mariuszilinskas.streamix.observability.context.LogContextManager;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.slf4j.MDC;

import static com.mariuszilinskas.streamix.observability.grpc.GrpcMetadataKeys.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GrpcServerInterceptorTest {

    private final GrpcServerInterceptor interceptor = new GrpcServerInterceptor("test-service", "test");

    @Mock
    private ServerCall<Object, Object> serverCall;

    @Mock
    private ServerCallHandler<Object, Object> next;

    @Mock
    private ServerCall.Listener<Object> listener;

    @BeforeEach
    void setUp() {
        when(next.startCall(any(), any())).thenReturn(listener);
    }

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void extractsCorrelationIdFromMetadata() {
        // Arrange
        Metadata headers = new Metadata();
        String correlationId = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
        headers.put(CORRELATION_ID_KEY, correlationId);

        doAnswer(invocation -> {
            assertThat(MDC.get(LogContext.MDC_CORRELATION_ID)).isEqualTo(correlationId);
            return null;
        }).when(listener).onHalfClose();

        // Act
        var wrapped = interceptor.interceptCall(serverCall, headers, next);

        // Assert
        assertThat(MDC.get(LogContext.MDC_CORRELATION_ID)).isNull();
        wrapped.onHalfClose();
        verify(listener).onHalfClose();
        assertThat(MDC.get(LogContext.MDC_CORRELATION_ID)).isNull();
    }

    @Test
    void generatesCorrelationIdWhenMissing() {
        // Arrange
        Metadata headers = new Metadata();

        doAnswer(invocation -> {
            String correlationId = MDC.get(LogContext.MDC_CORRELATION_ID);
            assertThat(LogContextManager.isValidCorrelationId(correlationId)).isTrue();
            return null;
        }).when(listener).onHalfClose();

        // Act
        interceptor.interceptCall(serverCall, headers, next).onHalfClose();

        // Assert
        verify(listener).onHalfClose();
    }

    @Test
    void extractsUserIdFromMetadata() {
        // Arrange
        Metadata headers = new Metadata();
        headers.put(USER_ID_KEY, "user-99");

        doAnswer(invocation -> {
            assertThat(MDC.get(LogContext.MDC_USER_ID)).isEqualTo("user-99");
            return null;
        }).when(listener).onHalfClose();

        // Act
        var wrapped = interceptor.interceptCall(serverCall, headers, next);

        // Assert
        assertThat(MDC.get(LogContext.MDC_USER_ID)).isNull();
        wrapped.onHalfClose();
        verify(listener).onHalfClose();
        assertThat(MDC.get(LogContext.MDC_USER_ID)).isNull();
    }

    @Test
    void echoesCorrelationIdInResponseHeaders() {
        // Arrange
        String correlationId = "a1b2c3d4-e5f6-7890-abcd-ef1234567890";
        Metadata inbound = new Metadata();
        inbound.put(CORRELATION_ID_KEY, correlationId);

        // Act
        interceptor.interceptCall(serverCall, inbound, next);

        @SuppressWarnings("unchecked")
        org.mockito.ArgumentCaptor<ServerCall<Object, Object>> callCaptor = org.mockito.ArgumentCaptor.forClass(
                ServerCall.class
        );

        // Assert
        verify(next).startCall(callCaptor.capture(), any());

        // Arrange
        Metadata outbound = new Metadata();

        // Act
        callCaptor.getValue().sendHeaders(outbound);

        // Assert
        assertThat(outbound.get(CORRELATION_ID_KEY)).isEqualTo(correlationId);
    }

    @Test
    void restoresMdcOnComplete() {
        // Arrange
        MDC.put("pre-existing", "value");
        Metadata headers = new Metadata();

        // Act
        ServerCall.Listener<Object> wrappedListener = interceptor.interceptCall(serverCall, headers, next);
        wrappedListener.onComplete();

        // Assert
        assertThat(MDC.get(LogContext.MDC_CORRELATION_ID)).isNull();
        assertThat(MDC.get("pre-existing")).isEqualTo("value");
    }

    @Test
    void restoresMdcOnCancel() {
        // Arrange
        MDC.put("pre-existing", "value");
        Metadata headers = new Metadata();

        // Act
        ServerCall.Listener<Object> wrappedListener = interceptor.interceptCall(serverCall, headers, next);
        wrappedListener.onCancel();

        // Assert
        assertThat(MDC.get(LogContext.MDC_CORRELATION_ID)).isNull();
        assertThat(MDC.get("pre-existing")).isEqualTo("value");
    }
}
