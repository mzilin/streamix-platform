package com.mariuszilinskas.streamix.accounts.user.service;

import com.mariuszilinskas.streamix.accounts.user.dto.AuthDetailsResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateEmailResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.UpdateUserRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.UserResponse;
import com.mariuszilinskas.streamix.accounts.user.dto.request.AccountDeletionRequest;
import com.mariuszilinskas.streamix.accounts.user.dto.request.InternalRegistrationRequest;

import java.util.UUID;

/**
 * Defines business operations for managing user accounts.
 */
public interface UserService {

    UserResponse createUser(InternalRegistrationRequest request);

    UserResponse getUser(UUID userId);

    UserResponse updateUser(UUID userId, UpdateUserRequest request);

    UpdateEmailResponse updateUserEmail(UUID userId, UpdateEmailRequest request);

    AuthDetailsResponse getUserAuthDetailsByEmail(String email);

    AuthDetailsResponse getUserAuthDetailsByUserId(UUID id);

    void requestDeletion(UUID userId, AccountDeletionRequest request);

    void deleteUser(UUID userId);

}
