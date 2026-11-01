package com.mariuszilinskas.streamix.auth.identity.controller;

import com.mariuszilinskas.streamix.auth.identity.dto.SetupCredentialsRequest;
import com.mariuszilinskas.streamix.auth.identity.service.CredentialService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/credentials")
@RequiredArgsConstructor
public class CredentialController {

    private final CredentialService credentialService;

    @PostMapping("/setup")
    public ResponseEntity<Void> setupCredentials(@Valid @RequestBody SetupCredentialsRequest request) {
        credentialService.setupCredentials(request);
        return new ResponseEntity<>(HttpStatus.CREATED);
    }

}
