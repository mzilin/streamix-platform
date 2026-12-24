package com.mariuszilinskas.streamix.security.service;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.web.constant.Headers;
import org.springframework.http.HttpHeaders;

public interface OutboundApiKeyService {

    StreamixService caller();

    String getApiKey(StreamixService target);

    default String getApiKey(String serviceName) {
        return getApiKey(StreamixService.fromId(serviceName));
    }

    default void apply(StreamixService target, HttpHeaders headers) {
        headers.set(Headers.API_KEY_HEADER, getApiKey(target));
        headers.set(Headers.SERVICE_NAME_HEADER, caller().id());
    }

    default void apply(String serviceName, HttpHeaders headers) {
        apply(StreamixService.fromId(serviceName), headers);
    }

}
