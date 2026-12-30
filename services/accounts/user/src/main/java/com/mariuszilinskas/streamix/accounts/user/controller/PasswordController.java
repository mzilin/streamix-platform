package com.mariuszilinskas.streamix.accounts.user.controller;

import com.mariuszilinskas.streamix.accounts.user.dto.PasswordRecoveryRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordResetRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.PasswordUpdateRequest;
import com.mariuszilinskas.streamix.accounts.user.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;

/**
 * Handles password recovery, reset, and update operations.
 */
@RestController
@RequestMapping("/passwords")
@RequiredArgsConstructor
public class PasswordController {

    private final PasswordService passwordService;

    @PutMapping("/recovery-requests")
    public ResponseEntity<Void> requestPasswordRecovery(@Valid @RequestBody PasswordRecoveryRequest request) {
        passwordService.requestPasswordRecovery(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/resets")
    public ResponseEntity<Void> resetPassword(@Valid @RequestBody PasswordResetRequest request) {
        passwordService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping
    public ResponseEntity<Void> updatePassword(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody PasswordUpdateRequest request
    ) {
        passwordService.updatePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

}
