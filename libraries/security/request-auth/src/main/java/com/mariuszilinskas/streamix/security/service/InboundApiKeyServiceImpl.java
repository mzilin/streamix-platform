package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.security.properties.SecurityProperties;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Map;
import java.util.stream.Collectors;

public final class InboundApiKeyServiceImpl implements InboundApiKeyService {

    private final Map<String, byte[]> expectedKeys;

    public InboundApiKeyServiceImpl(SecurityProperties properties) {
        var inboundKeys = properties.inboundKeys();

        if (inboundKeys == null || inboundKeys.isEmpty()) {
            throw new IllegalStateException("At least one inbound API key is required");
        }

        inboundKeys.forEach((serviceName, apiKey) -> {
            if (serviceName == null || serviceName.isBlank() || apiKey == null || apiKey.isBlank()) {
                throw new IllegalStateException("Invalid inbound API key configuration");
            }
        });

        expectedKeys = properties.inboundKeys()
                .entrySet()
                .stream()
                .collect(
                        Collectors.toUnmodifiableMap(
                                Map.Entry::getKey,
                                entry -> entry.getValue().getBytes(StandardCharsets.UTF_8)));
    }

    @Override
    public boolean isValidApiKey(String callerServiceName, String providedKey) {
        if (callerServiceName == null || providedKey == null || providedKey.isBlank()) {
            return false;
        }

        byte[] expected = expectedKeys.get(callerServiceName);
        return expected != null && MessageDigest.isEqual(expected, providedKey.getBytes(StandardCharsets.UTF_8));
    }

}
