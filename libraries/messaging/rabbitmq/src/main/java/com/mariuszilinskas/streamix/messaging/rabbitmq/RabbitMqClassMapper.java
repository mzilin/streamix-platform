package com.mariuszilinskas.streamix.messaging.rabbitmq;

import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.support.converter.ClassMapper;
import org.springframework.amqp.support.converter.MessageConversionException;

import java.util.Map;
import java.util.stream.Collectors;

// Only resolve known event IDs. Never interpret a header as a Java class name.
public final class RabbitMqClassMapper implements ClassMapper {

    private static final String TYPE_HEADER = "__TypeId__";

    private final Map<String, Class<?>> messageTypes;
    private final Map<Class<?>, String> eventTypes;

    public RabbitMqClassMapper(Map<String, Class<?>> messageTypes) {
        this.messageTypes = Map.copyOf(messageTypes);
        this.eventTypes = this.messageTypes.entrySet()
                .stream()
                .collect(Collectors.toUnmodifiableMap(Map.Entry::getValue, Map.Entry::getKey));
    }

    @Override
    public Class<?> toClass(MessageProperties properties) {
        Object header = properties.getHeaders().get(TYPE_HEADER);

        if (header instanceof String id) {
            Class<?> type = messageTypes.get(id);
            if (type != null) {
                return type;
            }
        }

        throw new MessageConversionException("Missing or unsupported RabbitMQ event type");
    }

    @Override
    public void fromClass(Class<?> type, MessageProperties properties) {
        String id = eventTypes.get(type);

        if (id == null) {
            throw new MessageConversionException("Unsupported RabbitMQ message class");
        }

        properties.setHeader(TYPE_HEADER, id);
    }

}
