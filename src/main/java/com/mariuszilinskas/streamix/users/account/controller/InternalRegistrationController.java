package com.mariuszilinskas.streamix.users.account.controller;

import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;
import com.mariuszilinskas.streamix.users.account.dto.response.InternalRegistrationResponse;
import com.mariuszilinskas.streamix.users.account.service.RegistrationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Internal REST API for registering new users, intended for service-to-service calls only.
 */
@RestController
@RequestMapping("/internal")
@RequiredArgsConstructor
public class InternalRegistrationController {

    private final RegistrationService registrationService;

    @PostMapping("/register")
    public ResponseEntity<InternalRegistrationResponse> registerUser(
            @Valid @RequestBody InternalRegistrationRequest request
    ) {
        var result = registrationService.registerUser(request);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.response());
    }

}
