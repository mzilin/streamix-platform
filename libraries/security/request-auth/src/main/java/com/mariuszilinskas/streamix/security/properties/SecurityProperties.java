package com.mariuszilinskas.streamix.security.properties;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import org.jspecify.annotations.NonNull;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.Map;

@ConfigurationProperties(prefix = "streamix.security")
public record SecurityProperties(
        Map<String, String> inboundKeys,
        Map<String, String> outboundKeys
) {
    public SecurityProperties {
        inboundKeys = validatedKeys("inbound", inboundKeys);
        outboundKeys = validatedKeys("outbound", outboundKeys);
    }

    private static Map<String, String> validatedKeys(String direction, Map<String, String> keys) {
        if (keys == null) {
            return Map.of();
        }

        keys.forEach((id, key) -> {
            StreamixService.fromId(id);
            if (key == null || key.isBlank() || key.contains("${")) {
                throw new IllegalStateException("Invalid " + direction + " API key for " + id);
            }
        });

        return Map.copyOf(keys);
    }

    @Override
    public @NonNull String toString() {
        return "SecurityProperties[inbound=" + inboundKeys.keySet()
                + ", outbound=" + outboundKeys.keySet() + "]";
    }

}
