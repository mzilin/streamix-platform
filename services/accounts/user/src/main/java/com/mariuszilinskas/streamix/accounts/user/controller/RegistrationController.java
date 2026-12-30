package com.mariuszilinskas.streamix.accounts.user.controller;

import com.mariuszilinskas.streamix.accounts.user.dto.request.RegistrationRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.response.RegistrationResponse;
import com.mariuszilinskas.streamix.accounts.user.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Handles public account registration.
 */
@RestController
@RequestMapping("/")
@RequiredArgsConstructor
public class RegistrationController {

    private final RegistrationService registrationService;

    @PostMapping
    public ResponseEntity<RegistrationResponse> register(@Valid @RequestBody RegistrationRequest request) {
        RegistrationResponse response = registrationService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

}
