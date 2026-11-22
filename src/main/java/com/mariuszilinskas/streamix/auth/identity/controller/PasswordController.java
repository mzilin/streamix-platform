package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.*;
import com.mariuszilinskas.streamix.auth.identity.service.PasswordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/password")
@RequiredArgsConstructor
public class PasswordController {

    private final PasswordService passwordService;

    @PutMapping("/verification")
    public ResponseEntity<Void> verifyPassword(
            @Valid @RequestBody PasswordVerificationRequest request
    ){
        passwordService.verifyPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/recovery-requests")
    public ResponseEntity<Void> requestPasswordRecovery(
            @Valid @RequestBody PasswordRecoveryRequest request
    ){
        passwordService.requestPasswordRecovery(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/resets")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody PasswordResetRequest request
    ){
        passwordService.resetPassword(request);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{userId}")
    public ResponseEntity<Void> updatePassword(
            @PathVariable UUID userId,
            @Valid @RequestBody PasswordUpdateRequest request
    ){
        passwordService.updatePassword(userId, request);
        return ResponseEntity.noContent().build();
    }

}
