package com.mariuszilinskas.streamix.catalog;

import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.mariuszilinskas.streamix.catalog.StreamixCluster.*;

public enum StreamixService {

    INFRA_GATEWAY("infra-gateway", INFRA), INFRA_DISCOVERY("infra-discovery", INFRA), AUTH_IDENTITY("auth-identity",
            AUTH), AUTH_SESSION("auth-session", AUTH), USERS_ACCOUNT("users-account", USERS), USERS_PROFILE(
                    "users-profile", USERS), USERS_WATCHLIST("users-watchlist", USERS), MEDIA_CATALOG("media-catalog",
                            MEDIA), DISCOVERY_SEARCH("discovery-search", DISCOVERY), STREAMING_PLAYBACK(
                                    "streaming-playback", STREAMING), STREAMING_WATCH_HISTORY("streaming-watch-history",
                                            STREAMING), BILLING_PAYMENTS("billing-payments",
                                                    BILLING), BILLING_SUBSCRIPTIONS("billing-subscriptions",
                                                            BILLING), COMMS_EMAIL("comms-email", COMMS);

    private static final Map<String, StreamixService> BY_ID = Arrays.stream(values()).collect(
            Collectors.toUnmodifiableMap(StreamixService::id, Function.identity())
    );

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
