package com.mariuszilinskas.vsp.auth.session.service;

import com.mariuszilinskas.vsp.auth.session.dto.LoginRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.UUID;

public interface SessionService {

    void authenticateUser(LoginRequest request, HttpServletResponse response);

    void refreshTokens(HttpServletRequest request, HttpServletResponse response);

    void logoutUser(HttpServletRequest request, HttpServletResponse response, UUID userId);

}
