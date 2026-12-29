package com.mariuszilinskas.streamix.catalog;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.mariuszilinskas.streamix.catalog.StreamixCluster.*;

public enum StreamixService {

    CORE_DISCOVERY("core-discovery", CORE),
    CORE_GATEWAY("core-gateway", CORE),
    ACCOUNTS_USER("accounts-user", ACCOUNTS),
    ACCOUNTS_PROFILE("accounts-profile", ACCOUNTS),
    ACCOUNTS_SESSION("accounts-session", ACCOUNTS),
    AUTH_IDENTITY("auth-identity", AUTH),
    BILLING_PAYMENTS("billing-payments", BILLING),
    BILLING_SUBSCRIPTIONS("billing-subscriptions", BILLING),
    COMMS_EMAIL("comms-email", COMMS),
    CONTENT_CATALOG("content-catalog", CONTENT),
    DISCOVERY_SEARCH("discovery-search", DISCOVERY),
    STREAMING_PLAYBACK("streaming-playback", STREAMING),
    STREAMING_WATCH_HISTORY("streaming-watch-history", STREAMING);

    private static final Map<String, StreamixService> BY_ID = Arrays.stream(values())
            .collect(Collectors.toUnmodifiableMap(StreamixService::id, Function.identity()));

    private final String id;
    private final StreamixCluster cluster;

    StreamixService(String id, StreamixCluster cluster) {
        if (id.isBlank()) {
            throw new IllegalArgumentException("Service ID is required");
        }
        this.id = id;
        this.cluster = Objects.requireNonNull(cluster);
    }

    public String id() {
        return id;
    }

    public StreamixCluster cluster() {
        return cluster;
    }

    public static boolean isKnownId(String id) {
        return id != null && BY_ID.containsKey(id);
    }

    public static StreamixService fromId(String id) {
        var service = id == null ? null : BY_ID.get(id);
        if (service == null) {
            throw new IllegalArgumentException("Unknown Streamix service ID: " + id);
        }
        return service;
    }

}
