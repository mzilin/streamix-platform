package com.mariuszilinskas.streamix.infra.gateway.filter;

import com.mariuszilinskas.streamix.infra.gateway.properties.AppProperties;
import com.mariuszilinskas.streamix.infra.gateway.dto.JwtPayload;
import com.mariuszilinskas.streamix.infra.gateway.service.JwtService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jspecify.annotations.NullMarked;
import org.springframework.http.HttpStatus;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.ReactiveSecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import org.springframework.web.util.pattern.PathPatternParser;
import reactor.core.publisher.Mono;

import java.util.*;
import java.util.stream.Stream;

import static com.mariuszilinskas.streamix.observability.context.LogContext.*;
import static com.mariuszilinskas.streamix.web.constant.Headers.*;

/**
 * Validates the JWT access token on each incoming request and populates the reactive security context.
 */
@Slf4j
@NullMarked
@Component
@RequiredArgsConstructor
public class AuthenticationFilter implements WebFilter {

    private final JwtService jwtService;
    private final AppProperties appProps;

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if (isPublicPath(exchange.getRequest())) {
            return chain.filter(exchange);
        }

        var payloadOpt = jwtService.extractPayload(exchange);
        if (payloadOpt.isEmpty()) {
            log.error("Access token is missing for a protected path");
            return onError(exchange);
        }

        JwtPayload payload = payloadOpt.get();
        String userId = payload.userId();
        List<GrantedAuthority> authorities = extractAuthorities(payload);
        String primaryRole = (payload.roles() != null && !payload.roles().isEmpty())
                ? payload.roles().getFirst()
                : null;

        var authentication = new UsernamePasswordAuthenticationToken(userId, null, authorities);
        log.info("Set security context {}", payload);

        ServerWebExchange mutatedExchange = exchange.mutate()
                .request(r -> r.headers(h -> {
                    h.set(USER_ID_HEADER, userId);
                    if (primaryRole != null) {
                        h.set(USER_ROLE_HEADER, primaryRole);
                    }
                }))
                .build();

        return chain.filter(mutatedExchange)
                .contextWrite(ctx -> {
                    Map<String, String> merged = new HashMap<>(
                            Objects.requireNonNull(ctx.getOrDefault(MDC_CONTEXT_KEY, Map.of()))
                    );
                    merged.put(MDC_USER_ID, userId);
                    return ctx.put(MDC_CONTEXT_KEY, merged);
                })
                .contextWrite(ReactiveSecurityContextHolder.withAuthentication(authentication));
    }

    private boolean isPublicPath(ServerHttpRequest request) {
        var security = appProps.security();
        var path = request.getPath().pathWithinApplication();
        List<String> methodPaths = switch (request.getMethod().name()) {
            case "GET" -> security.publicGetPaths();
            case "POST" -> security.publicPostPaths();
            case "PUT" -> security.publicPutPaths();
            default -> List.of();
        };
        return Stream.concat(methodPaths.stream(), security.anyMethodPaths().stream())
                .map(PathPatternParser.defaultInstance::parse)
                .anyMatch(pattern -> pattern.matches(path));
    }

    private List<GrantedAuthority> extractAuthorities(JwtPayload payload) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        if (payload.roles() != null) {
            authorities.addAll(payload.roles().stream()
                    .map(role -> new SimpleGrantedAuthority("ROLE_" + role))
                    .toList());
        }
        if (payload.authorities() != null) {
            authorities.addAll(payload.authorities().stream()
                    .map(SimpleGrantedAuthority::new)
                    .toList());
        }
        return authorities;
    }

    private Mono<Void> onError(ServerWebExchange exchange) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(HttpStatus.UNAUTHORIZED);
        return response.setComplete();
    }

}
