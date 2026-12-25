package com.mariuszilinskas.streamix.auth.session.controller;

import com.mariuszilinskas.streamix.auth.session.service.SessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;

/**
 * Handles token rotation and logout endpoints.
 */
@RestController
@RequestMapping()
@RequiredArgsConstructor
public class SessionController {

    private final SessionService sessionService;

    @PostMapping("/token")
    public ResponseEntity<Void> refreshTokens(
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        sessionService.refreshTokens(request, response);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logoutUser(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            HttpServletRequest request,
            HttpServletResponse response
    ) {
        sessionService.logoutUser(request, response, userId);
        return ResponseEntity.noContent().build();
    }

}
