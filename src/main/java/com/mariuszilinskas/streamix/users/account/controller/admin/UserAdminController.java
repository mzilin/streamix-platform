package com.mariuszilinskas.streamix.users.account.controller.admin;

import com.mariuszilinskas.streamix.users.account.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.users.account.model.UserRole;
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
@RequestMapping("/admin/users")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class UserAdminController {

    private final UserAdminService userAdminService;

    @GetMapping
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

    @PatchMapping("/{userId}/activate")
    public ResponseEntity<Void> activateUser(@PathVariable UUID userId){
        userAdminService.activateUser(userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{userId}/suspend")
    public ResponseEntity<Void> suspendUser(@PathVariable UUID userId){
        userAdminService.suspendUser(userId);
        return ResponseEntity.noContent().build();
    }

}
