package com.mariuszilinskas.streamix.core.gateway.service;

import com.mariuszilinskas.streamix.core.gateway.dto.JwtPayload;
import org.springframework.web.server.ServerWebExchange;

import java.util.Optional;

/**
 * Handles extraction and validation of JWT access tokens from incoming gateway requests.
 */
public interface JwtService {

    Optional<JwtPayload> extractPayload(ServerWebExchange exchange);

    String extractAccessToken(ServerWebExchange exchange);

}
