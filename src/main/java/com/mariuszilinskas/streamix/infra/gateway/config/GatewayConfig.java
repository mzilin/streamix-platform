package com.mariuszilinskas.streamix.infra.gateway.config;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.infra.gateway.properties.AppProperties;
import com.mariuszilinskas.streamix.infra.gateway.properties.AppProperties.RouteDefinition;
import com.mariuszilinskas.streamix.infra.gateway.properties.FrontendProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyService;
import lombok.RequiredArgsConstructor;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.GatewayFilterSpec;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import reactor.core.publisher.Mono;

import static com.mariuszilinskas.streamix.infra.gateway.constants.GatewayConstants.*;
import static com.mariuszilinskas.streamix.web.constant.Headers.RESPONSE_TIME_HEADER;

/**
 * Configures gateway routes, path rewriting and API key injection.
 */
@Configuration
@RequiredArgsConstructor
public class GatewayConfig {

    private final AppProperties appProperties;
    private final OutboundApiKeyService keys;
    private final FrontendProperties frontendProperties;

    @Bean
    public RouteLocator routes(RouteLocatorBuilder builder) {
        if (keys.caller() != StreamixService.INFRA_GATEWAY) {
            throw new IllegalStateException("Unexpected gateway application name");
        }
        var routes = builder.routes();

        registerRootRoute(routes);

        appProperties.routes()
                .forEach(route -> registerServiceRoute(routes, route));

        return routes.build();
    }

    private void registerRootRoute(RouteLocatorBuilder.Builder routes) {
        routes.route(route -> route
                .path("/")
                .filters(filters -> filters.redirect(302, frontendProperties.baseUrl()))
                .uri(frontendProperties.baseUrl()));
    }

    private void registerServiceRoute(RouteLocatorBuilder.Builder routes, RouteDefinition route) {
        String prefix = API_PREFIX + "/" + route.path();
        String pathPattern = prefix + "(?:/(?<segment>.*))?$";
        // Reject incomplete route configuration before accepting traffic.
        keys.getApiKey(route.service());
        String serviceUri = "lb://" + route.service().id();

        routes.route(builder -> builder
                .path(prefix + "/**")
                .filters(filters -> applyServiceFilters(filters, pathPattern, route.service()))
                .uri(serviceUri));
    }

    private GatewayFilterSpec applyServiceFilters(
            GatewayFilterSpec filters,
            String pathPattern,
            StreamixService target
    ) {
        return filters
                .rewritePath(pathPattern, "/${segment}")
                .filter(serviceCredentials(target))
                .filter(responseTimeFilter());
    }

    // Keep the key out of route filter descriptions exposed by actuator.
    private GatewayFilter serviceCredentials(StreamixService target) {
        return (exchange, chain) -> chain.filter(exchange.mutate()
                .request(request -> request.headers(headers -> keys.apply(target, headers)))
                .build());
    }

    private GatewayFilter responseTimeFilter() {
        return (exchange, chain) -> {
            long startTime = System.nanoTime();

            exchange.getResponse().beforeCommit(() -> {
                long duration = System.nanoTime() - startTime;
                long durationMillis = duration / 1_000_000;

                exchange.getResponse()
                        .getHeaders()
                        .set(RESPONSE_TIME_HEADER, durationMillis + "ms");

                return Mono.empty();
            });

            return chain.filter(exchange);
        };
    }

}
