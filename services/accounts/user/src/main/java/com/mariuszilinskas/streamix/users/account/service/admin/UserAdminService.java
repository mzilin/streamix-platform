package com.mariuszilinskas.streamix.users.account.service.admin;

import com.mariuszilinskas.streamix.users.account.dto.UserAdminResponse;
import com.mariuszilinskas.streamix.users.account.model.UserRole;

import java.util.List;
import java.util.UUID;

/**
 * Service for administrator-only user account management operations.
 */
public interface UserAdminService {

    List<UserAdminResponse> getUsers();

    void grantUserRole(UUID userId, UserRole userRole);

    void removeUserRole(UUID userId, UserRole userRole);

    void activateUser(UUID userId);

    void suspendUser(UUID userId);

}
