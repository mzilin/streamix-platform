package com.mariuszilinskas.streamix.auth.session.client;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.exception.UserRetrievalException;
import com.mariuszilinskas.streamix.auth.session.model.UserAuthority;
import com.mariuszilinskas.streamix.auth.session.model.UserRole;
import com.mariuszilinskas.streamix.auth.session.model.UserStatus;
import com.mariuszilinskas.streamix.contracts.grpc.user.AuthDetailsResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByEmailRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByUserIdRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class UserGrpcClient {

    private final UserServiceGrpc.UserServiceBlockingStub stub;

    public AuthDetails getAuthDetailsByEmail(String email) {
        try {
            var request = GetAuthDetailsByEmailRequest.newBuilder().setEmail(email).build();
            AuthDetailsResponse response = stub.getAuthDetailsByEmail(request);
            return toAuthDetails(response);
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new ResourceNotFoundException(AuthDetails.class, "email", "redacted");
            }
            log.error("gRPC email lookup failed with {}", ex.getStatus().getCode());
            throw new UserRetrievalException();
        }
    }

    public AuthDetails getAuthDetailsByUserId(UUID userId) {
        try {
            var request = GetAuthDetailsByUserIdRequest.newBuilder()
                    .setUserId(userId.toString())
                    .build();
            AuthDetailsResponse response = stub.getAuthDetailsByUserId(request);
            return toAuthDetails(response);
        } catch (StatusRuntimeException ex) {
            if (ex.getStatus().getCode() == Status.Code.NOT_FOUND) {
                throw new ResourceNotFoundException(AuthDetails.class, "id", userId);
            }
            log.error("gRPC failure getting auth details [userId: '{}'], status: {}",
                    userId, ex.getStatus().getCode());
            throw new UserRetrievalException();
        }
    }

    private AuthDetails toAuthDetails(AuthDetailsResponse response) {
        List<UserRole> roles = response.getRolesList().stream()
                .map(UserGrpcClient::toJavaRole)
                .toList();
        List<UserAuthority> authorities = response.getAuthoritiesList().stream()
                .map(UserGrpcClient::toJavaAuthority)
                .toList();
        UserStatus status = toJavaStatus(response.getStatus());
        return new AuthDetails(UUID.fromString(response.getUserId()), roles, authorities, status);
    }

    private static UserRole toJavaRole(
            com.mariuszilinskas.streamix.contracts.grpc.user.UserRole role
    ) {
        return switch (role) {
            case USER_ROLE_USER -> UserRole.USER;
            case USER_ROLE_ADMIN -> UserRole.ADMIN;
            default -> throw new IllegalStateException("Unexpected proto role: " + role);
        };
    }

    private static UserAuthority toJavaAuthority(
            com.mariuszilinskas.streamix.contracts.grpc.user.UserAuthority authority
    ) {
        return switch (authority) {
            case USER_AUTHORITY_MANAGE_SETTINGS -> UserAuthority.MANAGE_SETTINGS;
            default -> throw new IllegalStateException("Unexpected proto authority: " + authority);
        };
    }

    private static UserStatus toJavaStatus(
            com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus status
    ) {
        return switch (status) {
            case USER_STATUS_PENDING -> UserStatus.PENDING;
            case USER_STATUS_ACTIVE -> UserStatus.ACTIVE;
            case USER_STATUS_INACTIVE -> UserStatus.INACTIVE;
            case USER_STATUS_LOCKED -> UserStatus.LOCKED;
            case USER_STATUS_SUSPENDED -> UserStatus.SUSPENDED;
            default -> throw new IllegalStateException("Unexpected proto status: " + status);
        };
    }

}
