package com.mariuszilinskas.streamix.messaging.rabbitmq;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.MessageConversionException;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RabbitMqClassMapperTest {

    private RabbitMqClassMapper mapper;
    private MessageProperties properties;

    @BeforeEach
    void setUp() {
        mapper = new RabbitMqClassMapper(Map.of("example.created", Created.class, "example.updated", Updated.class));
        properties = new MessageProperties();
    }

    @Test
    void mapsEachClassToItsEventIdAndBack() {
        // Act
        mapper.fromClass(Created.class, properties);
        MessageProperties updated = new MessageProperties();
        mapper.fromClass(Updated.class, updated);

        // Assert
        assertEquals("example.created", properties.getHeaders().get("__TypeId__"));
        assertEquals(Created.class, mapper.toClass(properties));
        assertEquals("example.updated", updated.getHeaders().get("__TypeId__"));
        assertEquals(Updated.class, mapper.toClass(updated));
    }

    @Test
    void rejectsMissingTypeHeader() {
        // Act & Assert
        assertThrows(MessageConversionException.class, () -> mapper.toClass(properties));
    }

    @Test
    void rejectsUnknownIdsClassNamesAndNonStringHeaders() {
        // Act & Assert
        for (Object header : new Object[] {"example.deleted", Created.class.getName(), 42}) {
            properties.setHeader("__TypeId__", header);
            assertThrows(MessageConversionException.class, () -> mapper.toClass(properties));
        }
    }

    @Test
    void rejectsUnregisteredClasses() {
        // Act & Assert
        assertThrows(MessageConversionException.class, () -> mapper.fromClass(Object.class, properties));
    }

    @Test
    void rejectsMultipleEventIdsForTheSameClass() {
        // Arrange
        Map<String, Class<?>> types = Map.of("example.created", Created.class, "example.updated", Created.class);

        // Act & Assert
        assertThrows(IllegalStateException.class, () -> new RabbitMqClassMapper(types));
    }

    @Test
    void isolatesTheAllowlistFromChangesToTheSourceMap() {
        // Arrange
        Map<String, Class<?>> types = new HashMap<>();
        types.put("example.created", Created.class);
        var snapshot = new RabbitMqClassMapper(types);
        properties.setHeader("__TypeId__", "example.created");

        // Act
        types.put("example.created", Updated.class);

        assertEquals(Created.class, snapshot.toClass(properties));
    }

    private record Created() {}

    private record Updated() {}

}
