package com.mariuszilinskas.streamix.infra.gateway.properties;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

/**
 * Binds application-level configuration, route definitions and security path classifications.
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        List<RouteDefinition> routes,
        SecurityPaths security
) {

    public record RouteDefinition(String path, StreamixService service) {
        public RouteDefinition {
            if (path == null || path.isBlank() || service == null) {
                throw new IllegalArgumentException("A gateway route requires a path and service");
            }
        }
    }

    public record SecurityPaths(
            List<String> publicGetPaths,
            List<String> publicPostPaths,
            List<String> publicPutPaths,
            List<String> anyMethodPaths,
            List<String> adminPaths
    ) {
        public SecurityPaths {
            publicPutPaths = publicPutPaths == null ? List.of() : List.copyOf(publicPutPaths);
        }
    }

}
