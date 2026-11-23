package com.mariuszilinskas.streamix.users.account.controller.admin;

import com.mariuszilinskas.streamix.users.account.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.users.account.model.UserAuthority;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
import com.mariuszilinskas.streamix.users.account.model.UserStatus;
import com.mariuszilinskas.streamix.users.account.service.admin.UserAdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for administrator-only  user account management operations.
 */
@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping("/users")
    public ResponseEntity<List<UserAdminResponse>> getUsers(){
        List<UserAdminResponse> response = userAdminService.getUsers();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{userId}/role/{userRole}")
    public ResponseEntity<Void> grantUserRole(
            @PathVariable UUID userId,
            @PathVariable UserRole userRole
    ){
        userAdminService.grantUserRole(userId, userRole);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userId}/role/{userRole}")
    public ResponseEntity<Void> removeUserRole(
            @PathVariable UUID userId,
            @PathVariable UserRole userRole
    ){
        userAdminService.removeUserRole(userId, userRole);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{userId}/authority/{authority}")
    public ResponseEntity<Void> grantUserAuthority(
            @PathVariable UUID userId,
            @PathVariable UserAuthority authority
    ){
        userAdminService.grantUserAuthority(userId, authority);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{userId}/authority/{authority}")
    public ResponseEntity<Void> removeUserAuthority(
            @PathVariable UUID userId,
            @PathVariable UserAuthority authority
    ){
        userAdminService.removeUserAuthority(userId, authority);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{userId}/status/{status}")
    public ResponseEntity<Void> updateUserStatus(
            @PathVariable UUID userId,
            @PathVariable UserStatus status
    ){
        userAdminService.updateUserStatus(userId, status);
        return ResponseEntity.noContent().build();
    }

}
