package com.mariuszilinskas.streamix.core.gateway.config;

import org.jspecify.annotations.NonNull;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.route.Route;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.core.env.Environment;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

import static com.mariuszilinskas.streamix.web.constant.Headers.API_KEY_HEADER;
import static com.mariuszilinskas.streamix.web.constant.Headers.SERVICE_NAME_HEADER;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class GatewayRoutesTest {

    private final RouteLocator routes;
    private final Environment environment;

    @Autowired
    GatewayRoutesTest(@Qualifier("routes") RouteLocator routes, Environment environment) {
        this.routes = routes;
        this.environment = environment;
    }

    @ParameterizedTest
    @CsvSource(
        {
                "auth, auth-identity",
                "accounts, auth-identity",
                "sessions, accounts-session",
                "users, accounts-user",
                "profiles, accounts-profile",
                "content, content-catalog",
                "search, discovery-search",
                "playback, streaming-playback",
                "watch-history, streaming-watch-history",
                "payments, billing-payments",
                "subscriptions, billing-subscriptions"}
    )
    void usesCatalogDestinationAndReplacesUntrustedCredentials(String path, String target) {
        String expectedKey = environment.getRequiredProperty("streamix.security.outbound-keys." + target);

        for (String suffix : List.of("", "/nested/path")) {
            var exchange = MockServerWebExchange.from(
                    MockServerHttpRequest.get("http://localhost/api/v1/" + path + suffix)
                            .header(API_KEY_HEADER, "untrusted", "duplicate")
                            .header(SERVICE_NAME_HEADER, "accounts-session")
                            .build());
            var route = routes.getRoutes()
                    .filterWhen(candidate -> candidate.getPredicate().apply(exchange))
                    .single()
                    .block();
            assertNotNull(route);
            assertEquals("lb://" + target, route.getUri().toString());

            GatewayFilterChain chain = getChain(suffix, expectedKey, route);
            chain.filter(exchange).block();
        }
    }

    private static @NonNull GatewayFilterChain getChain(String suffix, String expectedKey, Route route) {
        GatewayFilterChain chain = forwarded -> {
            var request = forwarded.getRequest();
            var headers = request.getHeaders();
            assertEquals(List.of(expectedKey), headers.get(API_KEY_HEADER));
            assertEquals(List.of("core-gateway"), headers.get(SERVICE_NAME_HEADER));
            assertEquals(suffix.isEmpty() ? "/" : suffix, request.getURI().getPath());
            return Mono.empty();
        };
        for (var filter : route.getFilters().reversed()) {
            var next = chain;
            chain = current -> filter.filter(current, next);
        }
        return chain;
    }

}
