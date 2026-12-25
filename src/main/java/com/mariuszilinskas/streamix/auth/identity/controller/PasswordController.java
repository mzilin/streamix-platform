package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.*;
import com.mariuszilinskas.streamix.auth.identity.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    public ResponseEntity<Void> requestPasswordRecovery(
            @Valid @RequestBody PasswordRecoveryRequest request
    ){
        passwordService.requestPasswordRecovery(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/resets")
    // TODO: this needs to be a link
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody PasswordResetRequest request
    ){
        passwordService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping
    public ResponseEntity<Void> updatePassword(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody PasswordUpdateRequest request
    ){
        passwordService.updatePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

}
