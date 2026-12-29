package com.mariuszilinskas.streamix.accounts.session.service;

import com.mariuszilinskas.streamix.accounts.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.accounts.session.dto.TokenIssueResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.UUID;

/**
 * Manages the full lifecycle of a user session, including token issuance, rotation, and logout.
 */
public interface SessionService {

    TokenIssueResponse issueTokens(AuthDetails authDetails);

    void refreshTokens(HttpServletRequest request, HttpServletResponse response);

    void logoutUser(HttpServletRequest request, HttpServletResponse response, UUID userId);

}
