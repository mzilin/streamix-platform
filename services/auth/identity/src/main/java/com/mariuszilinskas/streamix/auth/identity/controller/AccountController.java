package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;

/**
 * Handles account registration, email verification, and account deletion requests.
 */
@RestController
@RequestMapping("/")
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

    @GetMapping("/verification/{token}")
    public ResponseEntity<Void> verifyEmail(@PathVariable String token) {
        accountService.verifyEmail(token);
        /*
         regexp = "[0-9a-f]{64}",
                message = "Verification token must be a valid 64-character hexadecimal string"
         */
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> requestDeletion(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody AccountDeletionRequest request
    ) {
        accountService.requestDeletion(userId, request);
        return ResponseEntity.accepted().build();
    }

}
