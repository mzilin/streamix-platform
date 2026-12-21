package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.EquivalentAddressGroup;
import io.grpc.NameResolver;
import io.grpc.Status;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscoveryClientNameResolverTest {

    @Mock
    private DiscoveryClient discoveryClient;

    @Mock
    private NameResolver.Listener2 listener;

    private DiscoveryClientNameResolver resolver;

    @BeforeEach
    void setUp() {
        resolver = new DiscoveryClientNameResolver(
                "my-service", discoveryClient, Runnable::run, Runnable::run
        );
    }

    @Test
    void neverRoutesToHttpPort() {
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(
                instance("10.0.0.1", 8080, null),
                instance("10.0.0.2", 8080, Map.of()),
                instance("10.0.0.3", 8080, Map.of("gRPC_port", "65536")),
                instance("10.0.0.4", 8080, Map.of("gRPC_port", "oops"))
        ));

        resolver.start(listener);
        verify(listener).onError(org.mockito.ArgumentMatchers.argThat(
                status -> status.getCode() == Status.Code.UNAVAILABLE));
    }

    @Test
    void discardsSnapshotSupersededDuringLookup() {
        var old = instance("10.0.0.1", 8080, Map.of("gRPC_port", "9100"));
        var fresh = instance("10.0.0.2", 8080, Map.of("gRPC_port", "9101"));
        when(discoveryClient.getInstances("my-service")).thenAnswer(invocation -> {
            resolver.refresh();
            return List.of(old);
        }).thenReturn(List.of(fresh));

        resolver.start(listener);

        var address = captureResult().getAddressesOrError().getValue().getFirst();
        assertThat(address.getAddresses()).containsExactly(new InetSocketAddress("10.0.0.2", 9101));
    }

    @Test
    void resolvesGrpcPortFromInstanceMetadata() {
        ServiceInstance instance = instance("10.0.0.1", 8080, Map.of("gRPC_port", "9090"));
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));

        resolver.start(listener);

        NameResolver.ResolutionResult result = captureResult();
        InetSocketAddress addr = (InetSocketAddress) result.getAddressesOrError().getValue().get(0).getAddresses().get(0);
        assertThat(addr.getPort()).isEqualTo(9090);
    }

    @Test
    void resolvesMultipleInstances() {
        ServiceInstance a = instance("10.0.0.1", 8080, Map.of("gRPC_port", "9090"));
        ServiceInstance b = instance("10.0.0.2", 8080, Map.of("gRPC_port", "9090"));
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(a, b));

        resolver.start(listener);

        assertThat(captureResult().getAddressesOrError().getValue()).hasSize(2);
    }

    @Test
    void reportsUnavailableWhenNoInstancesFound() {
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of());

        resolver.start(listener);

        verify(listener).onError(org.mockito.ArgumentMatchers.argThat(
                status -> status.getCode() == Status.Code.UNAVAILABLE));
    }

    @Test
    void refreshTriggersFreshLookup() {
        ServiceInstance instance = instance("10.0.0.1", 8080, Map.of("gRPC_port", "9090"));
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));

        resolver.start(listener);
        resolver.refresh();

        verify(listener, times(2)).onResult2(any());
    }

    @Test
    void doesNotPublishAfterShutdown() {
        ServiceInstance instance = instance("10.0.0.1", 8080, Map.of("gRPC_port", "9090"));
        when(discoveryClient.getInstances("my-service")).thenReturn(List.of(instance));
        resolver.start(listener);
        resolver.shutdown();
        resolver.refresh();

        verify(listener, times(1)).onResult2(any());
    }

    @Test
    void reportsUnavailableWhenDiscoveryThrows() {
        when(discoveryClient.getInstances("my-service")).thenThrow(new RuntimeException("Eureka down"));

        resolver.start(listener);

        verify(listener).onError(org.mockito.ArgumentMatchers.argThat(
                status -> status.getCode() == Status.Code.UNAVAILABLE));
    }

    @Test
    void shutdownDiscardsResultsQueuedForTheChannel() {
        var callbacks = new java.util.ArrayDeque<Runnable>();
        resolver = new DiscoveryClientNameResolver(
                "my-service", discoveryClient, Runnable::run, callbacks::add
        );
        resolver.start(listener);
        resolver.shutdown();
        callbacks.remove().run();
        org.mockito.Mockito.verifyNoInteractions(listener);
    }

    @Test
    void serviceAuthorityMatchesServiceName() {
        assertThat(resolver.getServiceAuthority()).isEqualTo("my-service");
    }

    private NameResolver.ResolutionResult captureResult() {
        ArgumentCaptor<NameResolver.ResolutionResult> captor = ArgumentCaptor.forClass(NameResolver.ResolutionResult.class);
        verify(listener).onResult2(captor.capture());
        return captor.getValue();
    }

    private ServiceInstance instance(String host, int port, Map<String, String> metadata) {
        var instance = new org.springframework.cloud.client.DefaultServiceInstance(
                "id", "my-service", host, port, false, metadata
        );
        return instance;
    }
}
