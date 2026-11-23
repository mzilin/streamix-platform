package com.mariuszilinskas.streamix.users.account.controller;

import com.mariuszilinskas.streamix.users.account.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.users.account.dto.DeleteUserRequest;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailRequest;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.users.account.dto.UpdateUserRequest;
import com.mariuszilinskas.streamix.users.account.dto.UserResponse;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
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
    public ResponseEntity<UserResponse> getUser(
            @RequestHeader(USER_ID_HEADER) UUID userId
    ) {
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

    @PatchMapping("/{userId}/verify")
    public ResponseEntity<Void> verifyUser(@RequestHeader(USER_ID_HEADER) UUID userId){
        userService.verifyUser(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/auth-details/by-email")
    public ResponseEntity<AuthDetailsResponse> getUserAuthDetailsByEmail(
            @Valid @Email @RequestParam String email
    ){
        AuthDetailsResponse response = userService.getUserAuthDetailsByEmail(email);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/auth-details/by-userid")
    public ResponseEntity<AuthDetailsResponse> getUserAuthDetailsByUserId(
            @Valid @RequestParam UUID userId
    ){
        AuthDetailsResponse response = userService.getUserAuthDetailsByUserId(userId);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteUser(
            @RequestHeader(USER_ID_HEADER) UUID userId,
            @Valid @RequestBody DeleteUserRequest request
    ) {
        userService.deleteUser(userId, request);
        return ResponseEntity.noContent().build();
    }

}
