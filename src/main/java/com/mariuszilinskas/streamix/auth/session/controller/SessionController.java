package com.mariuszilinskas.streamix.auth.session.controller;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.auth.session.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * This class provides REST APIs for handling CRUD operations related to authentication.
 *
 * @author Marius Zilinskas
 */
@RestController
@RequestMapping()
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    /**
     * POST /token/issue : Issues tokens for an authenticated user (internal endpoint).
     */
    @PostMapping("/token/issue")
    public ResponseEntity<TokenIssueResponse> issueTokens(@RequestBody AuthDetails authDetails) {
        TokenIssueResponse response = sessionService.issueTokens(authDetails);
        return ResponseEntity.ok(response);
    }

    /**
     * POST /auth/token : Refreshes authentication tokens.
     */
    @PostMapping("/token")
    public ResponseEntity<Void> refreshTokens(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        sessionService.refreshTokens(request, response);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

    /**
     * POST /auth/logout/{userId} : Logs out a user.
     */
    @PostMapping("/logout/{userId}")
    public ResponseEntity<Void> logoutUser(
            @PathVariable UUID userId,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        sessionService.logoutUser(request, response, userId);
        return new ResponseEntity<>(HttpStatus.NO_CONTENT);
    }

}
