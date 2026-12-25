package com.mariuszilinskas.streamix.users.account.grpc;

import com.mariuszilinskas.streamix.contracts.grpc.user.AuthDetailsResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByEmailRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByUserIdRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetUserRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserAuthority;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserRole;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus;
import com.mariuszilinskas.streamix.users.account.service.UserService;
import com.mariuszilinskas.streamix.web.exception.ResourceNotFoundException;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.server.service.GrpcService;

import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.*;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class UserGrpcService extends UserServiceGrpc.UserServiceImplBase {

    private final UserService userService;

    @Override
    public void getAuthDetailsByEmail(
            GetAuthDetailsByEmailRequest request,
            StreamObserver<AuthDetailsResponse> responseObserver
    ) {
        if (request.getEmail().isBlank()) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("email" + CANNOT_BE_BLANK)
                            .asRuntimeException()
            );
            return;
        }

        try {
            var dto = userService.getUserAuthDetailsByEmail(request.getEmail());
            responseObserver.onNext(toProto(dto));
            responseObserver.onCompleted();
        } catch (ResourceNotFoundException e) {
            responseObserver.onError(Status.NOT_FOUND.asRuntimeException());
        } catch (Exception e) {
            log.error("Unexpected error getting auth details by email", e);
            responseObserver.onError(Status.INTERNAL.asRuntimeException());
        }
    }

    @Override
    public void getAuthDetailsByUserId(
            GetAuthDetailsByUserIdRequest request,
            StreamObserver<AuthDetailsResponse> responseObserver
    ) {
        if (request.getUserId().isBlank()) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("user_id" + CANNOT_BE_BLANK)
                            .asRuntimeException()
            );
            return;
        }

        UUID userId;
        try {
            userId = UUID.fromString(request.getUserId());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid user_id format")
                            .asRuntimeException()
            );
            return;
        }

        try {
            var dto = userService.getUserAuthDetailsByUserId(userId);
            responseObserver.onNext(toProto(dto));
            responseObserver.onCompleted();
        } catch (ResourceNotFoundException e) {
            responseObserver.onError(Status.NOT_FOUND.asRuntimeException());
        } catch (Exception e) {
            log.error("Unexpected error getting auth details [userId: '{}']", userId, e);
            responseObserver.onError(Status.INTERNAL.asRuntimeException());
        }
    }

    @Override
    public void getUser(
            GetUserRequest request,
            StreamObserver<UserResponse> responseObserver
    ) {
        if (request.getUserId().isBlank()) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("user_id" + CANNOT_BE_BLANK)
                            .asRuntimeException()
            );
            return;
        }

        UUID userId;
        try {
            userId = UUID.fromString(request.getUserId());
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("Invalid user_id format")
                            .asRuntimeException()
            );
            return;
        }

        try {
            var dto = userService.getUser(userId);
            var response = UserResponse.newBuilder()
                    .setFirstName(dto.firstName())
                    .setLastName(dto.lastName())
                    .setEmail(dto.email())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (ResourceNotFoundException e) {
            responseObserver.onError(Status.NOT_FOUND.asRuntimeException());
        } catch (Exception e) {
            log.error("Unexpected error getting user [userId: '{}']", userId, e);
            responseObserver.onError(Status.INTERNAL.asRuntimeException());
        }
    }

    private AuthDetailsResponse toProto(
            com.mariuszilinskas.streamix.users.account.dto.AuthDetailsResponse dto
    ) {
        return AuthDetailsResponse.newBuilder()
                .setUserId(dto.userId().toString())
                .addAllRoles(dto.roles().stream().map(this::toProtoRole).toList())
                .addAllAuthorities(dto.authorities().stream().map(this::toProtoAuthority).toList())
                .setStatus(toProtoStatus(dto.status()))
                .build();
    }

    private UserRole toProtoRole(
            com.mariuszilinskas.streamix.users.account.model.UserRole role
    ) {
        return switch (role) {
            case USER -> UserRole.USER_ROLE_USER;
            case ADMIN -> UserRole.USER_ROLE_ADMIN;
        };
    }

    private UserAuthority toProtoAuthority(
            com.mariuszilinskas.streamix.users.account.model.UserAuthority authority
    ) {
        return switch (authority) {
            case MANAGE_SETTINGS ->
                    UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS;
        };
    }

    private UserStatus toProtoStatus(
            com.mariuszilinskas.streamix.users.account.model.UserStatus status
    ) {
        return switch (status) {
            case PENDING -> UserStatus.USER_STATUS_PENDING;
            case ACTIVE -> UserStatus.USER_STATUS_ACTIVE;
            case INACTIVE -> UserStatus.USER_STATUS_INACTIVE;
            case LOCKED -> UserStatus.USER_STATUS_LOCKED;
            case SUSPENDED -> UserStatus.USER_STATUS_SUSPENDED;
        };
    }
}
