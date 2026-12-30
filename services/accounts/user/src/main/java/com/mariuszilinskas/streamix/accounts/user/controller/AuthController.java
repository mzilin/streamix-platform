package com.mariuszilinskas.streamix.accounts.user.controller;

import com.mariuszilinskas.streamix.accounts.user.dto.LoginRequest;
import com.mariuszilinskas.streamix.accounts.user.service.AuthService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handles user authentication and login.
 */
@RestController
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/login")
    public ResponseEntity<Void> authenticateUser(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        authService.authenticateUser(request, response);
        return ResponseEntity.ok().build();
    }

}
