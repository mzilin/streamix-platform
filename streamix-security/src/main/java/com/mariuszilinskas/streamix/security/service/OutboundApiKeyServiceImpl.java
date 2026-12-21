package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class OutboundApiKeyServiceImpl implements OutboundApiKeyService {

    private final StreamixService caller;
    private final SecurityProperties properties;

    @Override
    public StreamixService caller() {
        return caller;
    }

    @Override
    public String getApiKey(StreamixService target) {
        String key = properties.outboundKeys().get(target.id());
        if (key == null) {
            throw new IllegalStateException("Missing outbound API key for " + target.id());
        }
        return key;
    }

}
