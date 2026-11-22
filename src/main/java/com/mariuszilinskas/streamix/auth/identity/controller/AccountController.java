package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.VerificationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

/**
 * Handles account registration, email verification, and account deletion requests.
 */
@RestController
@RequestMapping("/accounts")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(
            @Valid @RequestBody RegistrationRequest request
    ) {
        RegistrationResponse response = accountService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/verification")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerificationRequest request) {
        accountService.verifyEmail(request.token());
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> requestDeletion(
            @PathVariable UUID userId,
            @Valid @RequestBody AccountDeletionRequest request
    ) {
        accountService.requestDeletion(userId, request);
        return ResponseEntity.accepted().build();
    }

}
