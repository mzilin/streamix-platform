package com.mariuszilinskas.streamix.auth.session.grpc;

import com.mariuszilinskas.streamix.auth.session.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.session.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.auth.session.exception.UserStatusAccessException;
import com.mariuszilinskas.streamix.auth.session.model.UserAuthority;
import com.mariuszilinskas.streamix.auth.session.model.UserRole;
import com.mariuszilinskas.streamix.auth.session.model.UserStatus;
import com.mariuszilinskas.streamix.auth.session.service.SessionService;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensRequest;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensResponse;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.grpc.server.service.GrpcService;

import java.util.List;
import java.util.UUID;

import static com.mariuszilinskas.streamix.web.constant.ValidationMessages.CANNOT_BE_BLANK;

@Slf4j
@GrpcService
@RequiredArgsConstructor
public class TokenGrpcService extends TokenServiceGrpc.TokenServiceImplBase {

    private final SessionService sessionService;

    @Override
    public void issueTokens(
            IssueTokensRequest request, StreamObserver<IssueTokensResponse> responseObserver
    ) {
        if (request.getUserId().isBlank()) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT.withDescription("user_id " + CANNOT_BE_BLANK)
                            .asRuntimeException()
            );
            return;
        }

        AuthDetails authDetails;
        try {
            UUID userId = UUID.fromString(request.getUserId());
            if (request.getRolesCount() == 0) {
                responseObserver.onError(Status.INVALID_ARGUMENT.asRuntimeException());
                return;
            }
            List<UserRole> roles = request.getRolesList().stream()
                    .map(TokenGrpcService::toJavaRole)
                    .toList();
            List<UserAuthority> authorities = request.getAuthoritiesList().stream()
                    .map(TokenGrpcService::toJavaAuthority)
                    .toList();
            UserStatus status = toJavaStatus(request.getStatus());

            authDetails = new AuthDetails(userId, roles, authorities, status);
        } catch (IllegalArgumentException ex) {
            responseObserver.onError(Status.INVALID_ARGUMENT.asRuntimeException());
            return;
        }

        try {
            TokenIssueResponse result = sessionService.issueTokens(authDetails);

            var response = IssueTokensResponse.newBuilder()
                    .setAccessToken(result.accessToken())
                    .setRefreshToken(result.refreshToken())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (UserStatusAccessException e) {
            responseObserver.onError(Status.FAILED_PRECONDITION.asRuntimeException());
        } catch (Exception e) {
            log.error("Unexpected error issuing tokens for {}", authDetails.userId(), e);
            responseObserver.onError(Status.INTERNAL.asRuntimeException());
        }
    }

    private static UserRole toJavaRole(
            com.mariuszilinskas.streamix.contracts.grpc.user.UserRole role
    ) {
        return switch (role) {
            case USER_ROLE_USER -> UserRole.USER;
            case USER_ROLE_ADMIN -> UserRole.ADMIN;
            default -> throw new IllegalArgumentException("Unexpected proto role: " + role);
        };
    }

    private static UserAuthority toJavaAuthority(
            com.mariuszilinskas.streamix.contracts.grpc.user.UserAuthority authority
    ) {
        return switch (authority) {
            case USER_AUTHORITY_MANAGE_SETTINGS -> UserAuthority.MANAGE_SETTINGS;
            default -> throw new IllegalArgumentException("Invalid authority");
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
            default -> throw new IllegalArgumentException("Unexpected proto status: " + status);
        };
    }
}
