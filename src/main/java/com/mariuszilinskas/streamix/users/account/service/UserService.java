package com.mariuszilinskas.streamix.users.account.service;

import com.mariuszilinskas.streamix.users.account.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.users.account.dto.DeleteUserRequest;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailRequest;
import com.mariuszilinskas.streamix.users.account.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.users.account.dto.UpdateUserRequest;
import com.mariuszilinskas.streamix.users.account.dto.UserResponse;
import com.mariuszilinskas.streamix.users.account.dto.request.InternalRegistrationRequest;

import java.util.UUID;

/**
 * Defines business operations for managing user accounts.
 */
public interface UserService {

    UserResponse createUser(InternalRegistrationRequest request);

    UserResponse getUser(UUID userId);

    UserResponse updateUser(UUID userId, UpdateUserRequest request);

    UpdateEmailResponse updateUserEmail(UUID userId, UpdateEmailRequest request);

    void verifyUser(UUID userId);

    void activateUser(UUID userId);

    AuthDetailsResponse getUserAuthDetailsByEmail(String email);

    AuthDetailsResponse getUserAuthDetailsByUserId(UUID id);

    void deleteUser(UUID userId, DeleteUserRequest request);

}
