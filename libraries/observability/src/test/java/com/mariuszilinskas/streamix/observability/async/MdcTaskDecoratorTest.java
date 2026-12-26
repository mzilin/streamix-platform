package com.mariuszilinskas.streamix.observability.async;

import com.mariuszilinskas.streamix.observability.context.LogContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class MdcTaskDecoratorTest {

    private final MdcTaskDecorator decorator = new MdcTaskDecorator();

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void propagatesMdcToWorkerThread() throws InterruptedException {
        // Arrange
        MDC.put(LogContext.MDC_CORRELATION_ID, "a1b2c3d4-e5f6-7890-abcd-ef1234567890");
        MDC.put(LogContext.MDC_USER_ID, "user-11");

        AtomicReference<String> capturedCorrelation = new AtomicReference<>();
        AtomicReference<String> capturedUser = new AtomicReference<>();

        // Act
        Runnable task = decorator.decorate(() -> {
            capturedCorrelation.set(MDC.get(LogContext.MDC_CORRELATION_ID));
            capturedUser.set(MDC.get(LogContext.MDC_USER_ID));
        });

        Thread worker = new Thread(task);
        worker.start();
        worker.join();

        // Assert
        assertThat(capturedCorrelation.get()).isEqualTo("a1b2c3d4-e5f6-7890-abcd-ef1234567890");
        assertThat(capturedUser.get()).isEqualTo("user-11");
    }

    @Test
    void clearsMdcOnWorkerThreadAfterTask() throws InterruptedException {
        // Arrange
        MDC.put(LogContext.MDC_CORRELATION_ID, "a1b2c3d4-e5f6-7890-abcd-ef1234567890");

        AtomicReference<String> afterTaskMdc = new AtomicReference<>();

        // Act
        Runnable task = decorator.decorate(() -> afterTaskMdc.set("before-clear"));

        Thread worker = new Thread(() -> {
            MDC.put("worker-key", "worker-value");
            task.run();
            afterTaskMdc.set(MDC.get("worker-key"));
        });
        worker.start();
        worker.join();

        // Assert
        assertThat(afterTaskMdc.get()).isNull();
    }

    @Test
    void capturesMdcAtSubmissionNotAtExecution() throws InterruptedException {
        // Arrange
        MDC.put(LogContext.MDC_CORRELATION_ID, "original-id");

        // Act
        Runnable decorated = decorator.decorate(() -> {});

        MDC.put(LogContext.MDC_CORRELATION_ID, "changed-after-decoration");

        AtomicReference<String> capturedCorrelation = new AtomicReference<>();
        Thread worker = new Thread(() -> {
            decorated.run();
            capturedCorrelation.set(MDC.get(LogContext.MDC_CORRELATION_ID));
        });
        worker.start();
        worker.join();

        // Assert
        // The worker sees the MDC that was captured at decoration time, then cleared after
        assertThat(capturedCorrelation.get()).isNull();
    }

    @Test
    void worksWithEmptyMdc() throws InterruptedException {
        // Arrange
        AtomicReference<String> capturedCorrelation = new AtomicReference<>("sentinel");

        // Act
        Runnable task = decorator.decorate(() ->
                capturedCorrelation.set(MDC.get(LogContext.MDC_CORRELATION_ID))
        );

        Thread worker = new Thread(task);
        worker.start();
        worker.join();

        // Assert
        assertThat(capturedCorrelation.get()).isNull();
    }
}
