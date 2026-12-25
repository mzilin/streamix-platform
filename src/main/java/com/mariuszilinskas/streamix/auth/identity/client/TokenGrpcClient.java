package com.mariuszilinskas.streamix.auth.identity.client;

import com.mariuszilinskas.streamix.auth.identity.dto.AuthDetails;
import com.mariuszilinskas.streamix.auth.identity.dto.TokenIssueResponse;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensRequest;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensResponse;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserAuthority;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserRole;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus;
import com.mariuszilinskas.streamix.web.exception.DownstreamServiceException;
import io.grpc.StatusRuntimeException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import static com.mariuszilinskas.streamix.catalog.StreamixService.AUTH_SESSION;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenGrpcClient {

    private final TokenServiceGrpc.TokenServiceBlockingStub stub;

    public TokenIssueResponse issueTokens(AuthDetails authDetails) {
        try {
            IssueTokensRequest request = IssueTokensRequest.newBuilder()
                    .setUserId(authDetails.userId().toString())
                    .addAllRoles(authDetails.roles().stream()
                            .map(TokenGrpcClient::toProtoRole)
                            .toList())
                    .addAllAuthorities(authDetails.authorities().stream()
                            .map(TokenGrpcClient::toProtoAuthority)
                            .toList())
                    .setStatus(toProtoStatus(authDetails.status()))
                    .build();
            IssueTokensResponse response = stub.issueTokens(request);
            return new TokenIssueResponse(response.getAccessToken(), response.getRefreshToken());
        } catch (StatusRuntimeException ex) {
            log.error("gRPC token issuance failed, status: {}", ex.getStatus().getCode(), ex);
            throw new DownstreamServiceException(AUTH_SESSION.id(), ex);
        }
    }

    private static UserRole toProtoRole(
            com.mariuszilinskas.streamix.auth.identity.model.UserRole role
    ) {
        return switch (role) {
            case USER -> UserRole.USER_ROLE_USER;
            case ADMIN -> UserRole.USER_ROLE_ADMIN;
        };
    }

    private static UserAuthority toProtoAuthority(
            com.mariuszilinskas.streamix.auth.identity.model.UserAuthority authority
    ) {
        return switch (authority) {
            case MANAGE_SETTINGS ->
                    UserAuthority.USER_AUTHORITY_MANAGE_SETTINGS;
        };
    }

    private static UserStatus toProtoStatus(
            com.mariuszilinskas.streamix.auth.identity.model.UserStatus status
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
