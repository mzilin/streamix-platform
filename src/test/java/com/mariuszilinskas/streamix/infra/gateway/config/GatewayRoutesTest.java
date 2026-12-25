package com.mariuszilinskas.streamix.infra.gateway.config;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;

import static com.mariuszilinskas.streamix.web.constant.Headers.API_KEY_HEADER;
import static com.mariuszilinskas.streamix.web.constant.Headers.SERVICE_NAME_HEADER;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "streamix.security.outbound-keys.auth-identity=auth-test",
        "streamix.security.outbound-keys.auth-session=session-test",
        "streamix.security.outbound-keys.users-account=users-test",
        "streamix.security.outbound-keys.users-profile=users-test",
        "streamix.security.outbound-keys.users-watchlist=users-test",
        "streamix.security.outbound-keys.media-catalog=media-test",
        "streamix.security.outbound-keys.discovery-search=discovery-test",
        "streamix.security.outbound-keys.streaming-playback=streaming-test",
        "streamix.security.outbound-keys.streaming-watch-history=streaming-test",
        "streamix.security.outbound-keys.billing-payments=billing-test",
        "streamix.security.outbound-keys.billing-subscriptions=billing-test"
})
class GatewayRoutesTest {

    @Autowired
    @Qualifier("routes")
    private RouteLocator routes;

    @ParameterizedTest
    @CsvSource({
            "auth, auth-identity, auth-test",
            "accounts, auth-identity, auth-test",
            "sessions, auth-session, session-test",
            "users, users-account, users-test",
            "profiles, users-profile, users-test",
            "watchlist, users-watchlist, users-test",
            "media, media-catalog, media-test",
            "search, discovery-search, discovery-test",
            "playback, streaming-playback, streaming-test",
            "watch-history, streaming-watch-history, streaming-test",
            "payments, billing-payments, billing-test",
            "subscriptions, billing-subscriptions, billing-test"
    })
    void usesCatalogDestinationAndReplacesUntrustedCredentials(
            String path, String target, String key
    ) {
        for (String suffix : List.of("", "/nested/path")) {
            var exchange = MockServerWebExchange.from(MockServerHttpRequest
                    .get("http://localhost/api/v1/" + path + suffix)
                    .header(API_KEY_HEADER, "untrusted", "duplicate")
                    .header(SERVICE_NAME_HEADER, "auth-session")
                    .build());
            var route = routes.getRoutes()
                    .filterWhen(candidate -> candidate.getPredicate().apply(exchange))
                    .single()
                    .block();
            assertNotNull(route);
            assertEquals("lb://" + target, route.getUri().toString());

            GatewayFilterChain chain = forwarded -> {
                var request = forwarded.getRequest();
                var headers = request.getHeaders();
                assertEquals(List.of(key), headers.get(API_KEY_HEADER));
                assertEquals(List.of("infra-gateway"), headers.get(SERVICE_NAME_HEADER));
                assertEquals(suffix.isEmpty() ? "/" : suffix, request.getURI().getPath());
                return Mono.empty();
            };
            for (var filter : route.getFilters().reversed()) {
                var next = chain;
                chain = current -> filter.filter(current, next);
            }
            chain.filter(exchange).block();
        }
    }
}
