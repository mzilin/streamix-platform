package com.mariuszilinskas.streamix.auth.identity.service;

import com.mariuszilinskas.streamix.auth.identity.dto.LoginRequest;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensRequest;
import com.mariuszilinskas.streamix.contracts.grpc.auth.IssueTokensResponse;
import com.mariuszilinskas.streamix.contracts.grpc.auth.TokenServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.AuthDetailsResponse;
import com.mariuszilinskas.streamix.contracts.grpc.user.GetAuthDetailsByEmailRequest;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserRole;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserServiceGrpc;
import com.mariuszilinskas.streamix.contracts.grpc.user.UserStatus;
import com.mariuszilinskas.streamix.grpc.commons.interceptor.GrpcApiKeyServerInterceptor;
import com.mariuszilinskas.streamix.security.properties.SecurityProperties;
import com.mariuszilinskas.streamix.security.service.InboundApiKeyServiceImpl;
import io.grpc.BindableService;
import io.grpc.Context;
import io.grpc.Server;
import io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cloud.client.DefaultServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:grpc;MODE=PostgreSQL;"
                + "INIT=CREATE SCHEMA IF NOT EXISTS streamix_identity"
})
class AuthServiceIntegrationTest {

    @Value("${streamix.security.outbound-keys.users-account}")
    private String accountApiKey;

    @Value("${streamix.security.outbound-keys.auth-session}")
    private String sessionApiKey;

    @MockitoBean
    private DiscoveryClient discovery;

    private UUID id;
    private String password;

    @BeforeEach
    void setUp(@Autowired PasswordService passwords, @Autowired PasswordEncoder encoder) {
        id = UUID.randomUUID();
        password = "test-only Password2!";
        passwords.setupPassword(id, encoder.encode(password));
    }

    // TODO: fix this test 
    // @Test
    // void loginDiscoversBothTargetsAndSendsOutboundKeysAndDeadlines(
    //         @Autowired AuthService auth
    // ) throws Exception {
    //     // Arrange
    //     assertEquals("dns", io.grpc.NameResolverRegistry.getDefaultRegistry().getDefaultScheme());
    //     var users = new UserServiceGrpc.UserServiceImplBase() {
    //         @Override
    //         public void getAuthDetailsByEmail(
    //                 GetAuthDetailsByEmailRequest request,
    //                 StreamObserver<AuthDetailsResponse> out
    //         ) {
    //             assertNotNull(Context.current().getDeadline());
    //             out.onNext(AuthDetailsResponse.newBuilder()
    //                     .setUserId(id.toString())
    //                     .addRoles(UserRole.USER_ROLE_USER)
    //                     .setStatus(UserStatus.USER_STATUS_ACTIVE).build());
    //             out.onCompleted();
    //         }
    //     };
    //     var tokens = new TokenServiceGrpc.TokenServiceImplBase() {
    //         @Override
    //         public void issueTokens(
    //                 IssueTokensRequest request,
    //                 StreamObserver<IssueTokensResponse> out
    //         ) {
    //             assertNotNull(Context.current().getDeadline());
    //             assertEquals(id.toString(), request.getUserId());
    //             assertEquals(UserRole.USER_ROLE_USER, request.getRoles(0));
    //             out.onNext(IssueTokensResponse.newBuilder()
    //                     .setAccessToken("access").setRefreshToken("refresh").build());
    //             out.onCompleted();
    //         }
    //     };
    //     var account = serve("users-account", accountApiKey, users,
    //             UserServiceGrpc.getGetAuthDetailsByEmailMethod().getFullMethodName());
    //     try {
    //         var session = serve("auth-session", sessionApiKey, tokens,
    //                 TokenServiceGrpc.getIssueTokensMethod().getFullMethodName());
    //         try {
    //             var response = new MockHttpServletResponse();

    //             // Act
    //             auth.authenticateUser(new LoginRequest("alex@example.org", password), response);

    //             // Assert
    //             assertEquals(2, response.getHeaders("Set-Cookie").size());
    //         } finally {
    //             session.shutdownNow();
    //         }
    //     } finally {
    //         account.shutdownNow();
    //     }
    // }

    private Server serve(String target, String key, BindableService service, String method)
            throws Exception {
        var properties = new SecurityProperties(Map.of("auth-identity", key), null);
        var security = new GrpcApiKeyServerInterceptor(
                new InboundApiKeyServiceImpl(properties),
                Map.of(method, Set.of("auth-identity"))
        );
        var address = new InetSocketAddress("127.0.0.1", 0);
        var server = NettyServerBuilder.forAddress(address).addService(service).intercept(security)
                .build().start();
        var instance = new DefaultServiceInstance("id", target, "127.0.0.1", 8080, false,
                Map.of("gRPC_port", Integer.toString(server.getPort())));
        when(discovery.getInstances(target)).thenReturn(List.of(instance));
        return server;
    }
}
