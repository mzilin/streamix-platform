package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.request.DeleteAccountRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegisterRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.VerifyEmailRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegisterResponse;
import com.mariuszilinskas.streamix.auth.identity.service.AccountDeletionService;
import com.mariuszilinskas.streamix.auth.identity.service.RegistrationService;
import com.mariuszilinskas.streamix.auth.identity.service.VerificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/identity/account")
@RequiredArgsConstructor
public class AccountController {

    private final RegistrationService registrationService;
    private final VerificationService verificationService;
    private final AccountDeletionService accountDeletionService;

    @RequestMapping("/registration")
    public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
        RegisterResponse response = registrationService.register(request);
        return ResponseEntity.accepted().body(response);
    }

    @PatchMapping("/verification")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerifyEmailRequest request) {
        verificationService.verifyToken(request.token());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/deletion")
    public ResponseEntity<Void> requestAccountDeletion(
            @Valid @RequestBody DeleteAccountRequest request
    ) {
        accountDeletionService.requestDeletion(request);
        return ResponseEntity.accepted().build();
    }

}
