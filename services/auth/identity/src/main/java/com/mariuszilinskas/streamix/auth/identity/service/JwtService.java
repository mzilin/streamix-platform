package com.mariuszilinskas.streamix.auth.identity.service;

import jakarta.servlet.http.HttpServletResponse;

/**
 * Sets JWT access and refresh tokens as HTTP-only cookies on the response.
 */
public interface JwtService {

    void setAuthCookies(HttpServletResponse response, String accessToken, String refreshToken);

}
