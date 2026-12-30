package com.mariuszilinskas.streamix.accounts.session.grpc;

import com.mariuszilinskas.streamix.accounts.session.service.JwtService;
import com.mariuszilinskas.streamix.accounts.session.service.RefreshTokenService;
import com.mariuszilinskas.streamix.accounts.session.util.SessionUtils;
import com.mariuszilinskas.streamix.catalog.StreamixService;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensRequest;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserRole;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyClientInterceptor;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.OutboundApiKeyServiceImpl;
import io.grpc.Channel;
import io.grpc.ClientInterceptors;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Status;
import io.grpc.StatusRuntimeException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.grpc.server.lifecycle.GrpcServerLifecycle;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class TokenGrpcServiceIntegrationTest {

    @Value("${streamix.security.inbound-keys.auth-identity}")
    private String identityApiKey;

    @Value("${streamix.security.inbound-keys.accounts-user}")
    private String userApiKey;

    @Value("${streamix.security.inbound-keys.core-gateway}")
    private String gatewayApiKey;

    @MockitoBean
    private RefreshTokenService refreshTokens;

    private ManagedChannel channel;
    private TokenServiceGrpc.TokenServiceBlockingStub identity;
    private IssueTokensRequest request;

    @DynamicPropertySource
    static void signingKeys(DynamicPropertyRegistry properties) {
        properties.add("jwt.access-token-secret", TokenGrpcServiceIntegrationTest::testKey);
        properties.add("jwt.refresh-token-secret", TokenGrpcServiceIntegrationTest::testKey);
    }

    private static String testKey() {
        byte[] bytes = new byte[64];
        new java.security.SecureRandom().nextBytes(bytes);
        return java.util.Base64.getEncoder().encodeToString(bytes);
    }

    @BeforeEach
    void setUp(@Autowired GrpcServerLifecycle server) {
        channel = ManagedChannelBuilder.forAddress("127.0.0.1", server.getPort()).usePlaintext().build();
        identity = TokenServiceGrpc.newBlockingStub(caller("auth-identity", identityApiKey));
        request = IssueTokensRequest.newBuilder()
                .setUserId(UUID.randomUUID().toString())
                .addRoles(UserRole.USER_ROLE_USER)
                .setStatus(UserStatus.USER_STATUS_ACTIVE)
                .build();
    }

    @AfterEach
    void disconnect() {
        channel.shutdownNow();
    }

    @Test
    void rejectsGatewayTokenRequests() {
        // Arrange
        var gateway = TokenServiceGrpc.newBlockingStub(caller("core-gateway", gatewayApiKey))
                .withDeadlineAfter(5, TimeUnit.SECONDS);

        // Act & Assert
        var denied = assertThrows(StatusRuntimeException.class, () -> gateway.issueTokens(request));
        assertEquals(Status.Code.PERMISSION_DENIED, denied.getStatus().getCode());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void rejectsMissingUserStatus() {
        // Arrange
        var invalid = request.toBuilder().clearStatus().build();
        var stub = identity.withDeadlineAfter(5, TimeUnit.SECONDS);

        // Act & Assert
        var error = assertThrows(StatusRuntimeException.class, () -> stub.issueTokens(invalid));
        assertEquals(Status.Code.INVALID_ARGUMENT, error.getStatus().getCode());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void rejectsLockedUser() {
        // Arrange
        var locked = request.toBuilder().setStatus(UserStatus.USER_STATUS_LOCKED).build();
        var stub = identity.withDeadlineAfter(5, TimeUnit.SECONDS);

        // Act & Assert
        var error = assertThrows(StatusRuntimeException.class, () -> stub.issueTokens(locked));
        assertEquals(Status.Code.FAILED_PRECONDITION, error.getStatus().getCode());
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void issuesTokensForActiveUser(@Autowired JwtService jwt) {
        // Arrange
        UUID id = UUID.fromString(request.getUserId());

        // Act
        var tokens = identity.withDeadlineAfter(5, TimeUnit.SECONDS).issueTokens(request);

        // Assert
        assertEquals(id, jwt.extractUserIdFromToken(tokens.getAccessToken(), SessionUtils.ACCESS_TOKEN_NAME));
        assertEquals(id, jwt.extractUserIdFromToken(tokens.getRefreshToken(), SessionUtils.REFRESH_TOKEN_NAME));
        verify(refreshTokens).createRefreshToken(jwt.extractRefreshTokenId(tokens.getRefreshToken()), id);
    }

    @ParameterizedTest
    @EnumSource(value = UserStatus.class, names = {"USER_STATUS_PENDING", "USER_STATUS_ACTIVE"})
    void allowsAccountsUserToIssueTokens(UserStatus status, @Autowired JwtService jwt) {
        // Arrange
        var user = TokenServiceGrpc.newBlockingStub(caller("accounts-user", userApiKey))
                .withDeadlineAfter(5, TimeUnit.SECONDS);
        var login = request.toBuilder().setStatus(status).build();
        UUID id = UUID.fromString(login.getUserId());

        // Act
        var tokens = user.issueTokens(login);

        // Assert
        assertEquals(id, jwt.extractUserIdFromToken(tokens.getAccessToken(), SessionUtils.ACCESS_TOKEN_NAME));
        assertEquals(id, jwt.extractUserIdFromToken(tokens.getRefreshToken(), SessionUtils.REFRESH_TOKEN_NAME));
        verify(refreshTokens).createRefreshToken(jwt.extractRefreshTokenId(tokens.getRefreshToken()), id);
    }

    private Channel caller(String name, String key) {
        var target = StreamixService.ACCOUNTS_SESSION;
        var properties = new SecurityProperties(null, Map.of(target.id(), key));
        var keys = new OutboundApiKeyServiceImpl(StreamixService.fromId(name), properties);
        return ClientInterceptors.intercept(channel, new GrpcApiKeyClientInterceptor(target, keys));
    }

}
