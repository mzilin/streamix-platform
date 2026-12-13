package com.mariuszilinskas.streamix.auth.session.controller;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.auth.session.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Handles token issuance, rotation, and logout endpoints.
 */
@RestController
@RequestMapping()
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping("/token/issue")
    public ResponseEntity<TokenIssueResponse> issueTokens(@RequestBody AuthDetails authDetails) {
        TokenIssueResponse response = sessionService.issueTokens(authDetails);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/token")
    public ResponseEntity<Void> refreshTokens(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        sessionService.refreshTokens(request, response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout/{userId}")
    public ResponseEntity<Void> logoutUser(
            @PathVariable UUID userId,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        sessionService.logoutUser(request, response, userId);
        return ResponseEntity.noContent().build();
    }

}
