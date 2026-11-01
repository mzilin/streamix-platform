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

/**
 * This class provides REST APIs for handling CRUD operations related to users.
 *
 * @author Marius Zilinskas
 */
@RestController
@RequestMapping("/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/{userId}")
    public ResponseEntity<UserResponse> getUser(@PathVariable UUID userId) {
        UserResponse response = userService.getUser(userId);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{userId}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserRequest request
    ) {
        UserResponse response = userService.updateUser(userId, request);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{userId}/email")
    public ResponseEntity<UpdateEmailResponse> updateUserEmail(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateEmailRequest request
    ) {
        UpdateEmailResponse response = userService.updateUserEmail(userId, request);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/{userId}/verify")
    public ResponseEntity<Void> verifyUser(@PathVariable UUID userId){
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

    @DeleteMapping("/{userId}")
    public ResponseEntity<Void> deleteUser(
            @PathVariable UUID userId,
            @Valid @RequestBody DeleteUserRequest request
    ) {
        userService.deleteUser(userId, request);
        return ResponseEntity.noContent().build();
    }

}
