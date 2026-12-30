package com.mariuszilinskas.streamix.accounts.user.controller;

import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateUserRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.accounts.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.Headers.USER_ID_HEADER;

/**
 * REST API for user account management operations.
 */
@RestController
@RequestMapping("/")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping
    public ResponseEntity<UserResponse> getUser(@RequestHeader(USER_ID_HEADER) UUID userId) {
        UserResponse response = userService.getUser(userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping
    public ResponseEntity<UserResponse> updateUser(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserResponse response = userService.updateUser(userId, request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/email")
    public ResponseEntity<UpdateEmailResponse> updateUserEmail(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody UpdateEmailRequest request
    ) {
        UpdateEmailResponse response = userService.updateUserEmail(userId, request);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping
    public ResponseEntity<Void> requestDeletion(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody AccountDeletionRequest request
    ) {
        userService.requestDeletion(userId, request);
        return ResponseEntity.accepted().build();
    }

}
