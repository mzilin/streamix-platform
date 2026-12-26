package com.mariuszilinskas.streamix.grpc.commons.security;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import io.grpc.MethodDescriptor;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public record GrpcAccessPolicy(Map<String, Set<String>> callersByMethod) {

    public GrpcAccessPolicy {
        if (callersByMethod.isEmpty()) {
            throw new IllegalArgumentException("At least one RPC access rule is required");
        }

        callersByMethod = callersByMethod.entrySet().stream()
                .collect(Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> {
                            if (entry.getValue().isEmpty()) {
                                throw new IllegalArgumentException("No callers configured for " + entry.getKey());
                            }
                            return Set.copyOf(entry.getValue());
                        }
                ));
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {

        private final Map<String, Set<String>> rules = new HashMap<>();

        private Builder() {
        }

        public Builder allow(MethodDescriptor<?, ?> method, StreamixService... callers) {
            var services = Set.of(callers);
            if (services.isEmpty()) {
                throw new IllegalArgumentException("An RPC requires at least one caller");
            }

            String name = method.getFullMethodName();
            var ids = services.stream()
                    .map(StreamixService::id)
                    .collect(Collectors.toUnmodifiableSet());

            if (rules.putIfAbsent(name, ids) != null) {
                throw new IllegalArgumentException("Duplicate access policy for " + name);
            }

            return this;
        }

        public GrpcAccessPolicy build() {
            return new GrpcAccessPolicy(rules);
        }
    }

}