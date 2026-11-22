package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.request.VerificationRequest;
import com.mariuszilinskas.streamix.auth.identity.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.auth.identity.service.AccountService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/identity/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    @PostMapping("/register")
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegistrationRequest request) {
        RegistrationResponse response = accountService.register(request);
        return ResponseEntity.accepted().body(response);
    }

    @PatchMapping("/verify")
    public ResponseEntity<Void> verifyEmail(@Valid @RequestBody VerificationRequest request) {
        accountService.verifyEmail(request.token());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/delete")
    public ResponseEntity<Void> requestDeletion(@Valid @RequestBody AccountDeletionRequest request) {
        accountService.requestDeletion(request);
        return ResponseEntity.accepted().build();
    }

}
