package com.mariuszilinskas.streamix.auth.session.service;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.TokenIssueResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.UUID;

public interface SessionService {

    TokenIssueResponse issueTokens(AuthDetails authDetails);

    void refreshTokens(HttpServletRequest request, HttpServletResponse response);

    void logoutUser(HttpServletRequest request, HttpServletResponse response, UUID userId);

}
