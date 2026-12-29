package com.mariuszilinskas.streamix.observability.context;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class LogContextManagerTest {

    @AfterEach
    void tearDown() {
        MDC.clear();
    }

    @Test
    void putShouldStoreValidKeyAndValue() {
        // Act
        LogContextManager.put("test-key", "test-value");

        // Assert
        assertEquals("test-value", MDC.get("test-key"));
    }

    @Test
    void putShouldIgnoreBlankKey() {
        // Act
        LogContextManager.put("   ", "test-value");

        // Assert
        assertTrue(MDC.getCopyOfContextMap() == null || MDC.getCopyOfContextMap().isEmpty());
    }

    @Test
    void putShouldIgnoreNullValue() {
        // Act
        LogContextManager.put("test-key", null);

        // Assert
        assertNull(MDC.get("test-key"));
    }

    @Test
    void putShouldIgnoreBlankValue() {
        // Act
        LogContextManager.put("test-key", "   ");

        // Assert
        assertNull(MDC.get("test-key"));
    }

    @Test
    void removeShouldRemoveExistingValue() {
        // Arrange
        MDC.put("test-key", "test-value");

        // Act
        LogContextManager.remove("test-key");

        // Assert
        assertNull(MDC.get("test-key"));
    }

    @Test
    void removeShouldIgnoreNullKey() {
        // Arrange
        MDC.put("test-key", "test-value");

        // Act
        LogContextManager.remove(null);

        // Assert
        assertEquals("test-value", MDC.get("test-key"));
    }

    @Test
    void removeShouldIgnoreBlankKey() {
        // Arrange
        MDC.put("test-key", "test-value");

        // Act
        LogContextManager.remove("   ");

        // Assert
        assertEquals("test-value", MDC.get("test-key"));
    }

    @Test
    void resolveCorrelationIdShouldReturnValidCorrelationIdUnchanged() {
        // Arrange
        String correlationId = UUID.randomUUID().toString();

        // Act
        String result = LogContextManager.resolveCorrelationId(correlationId);

        // Assert
        assertEquals(correlationId, result);
    }

    @Test
    void resolveCorrelationIdShouldGenerateNewIdForNullValue() {
        // Act
        String result = LogContextManager.resolveCorrelationId(null);

        // Assert
        assertNotNull(result);
        assertTrue(LogContextManager.isValidCorrelationId(result));
    }

    @Test
    void resolveCorrelationIdShouldGenerateNewIdForBlankValue() {
        // Act
        String result = LogContextManager.resolveCorrelationId("   ");

        // Assert
        assertNotNull(result);
        assertTrue(LogContextManager.isValidCorrelationId(result));
    }

    @Test
    void resolveCorrelationIdShouldGenerateNewIdForInvalidValue() {
        // Act
        String result = LogContextManager.resolveCorrelationId("not-a-uuid");

        // Assert
        assertNotNull(result);
        assertTrue(LogContextManager.isValidCorrelationId(result));
    }

    @Test
    void isValidCorrelationIdShouldReturnTrueForValidUuid() {
        // Arrange
        String correlationId = UUID.randomUUID().toString();

        // Act & Assert
        assertTrue(LogContextManager.isValidCorrelationId(correlationId));
    }

    @Test
    void isValidCorrelationIdShouldReturnFalseForNull() {
        assertFalse(LogContextManager.isValidCorrelationId(null));
    }

    @Test
    void isValidCorrelationIdShouldReturnFalseForBlankValue() {
        assertFalse(LogContextManager.isValidCorrelationId(""));
        assertFalse(LogContextManager.isValidCorrelationId("   "));
    }

    @Test
    void isValidCorrelationIdShouldReturnFalseForInvalidUuid() {
        assertFalse(LogContextManager.isValidCorrelationId("not-a-uuid"));
        assertFalse(LogContextManager.isValidCorrelationId("12345"));
        assertFalse(LogContextManager.isValidCorrelationId("550e8400-e29b-41d4-a716"));
    }

    @Test
    void isValidCorrelationIdShouldAcceptUuidWithUppercaseCharacters() {
        // Arrange
        String correlationId = UUID.randomUUID().toString().toUpperCase();

        // Act & Assert
        assertTrue(LogContextManager.isValidCorrelationId(correlationId));
    }

}
