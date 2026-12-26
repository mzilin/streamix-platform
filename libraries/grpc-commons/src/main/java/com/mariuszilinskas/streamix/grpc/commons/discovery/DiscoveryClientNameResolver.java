package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.EquivalentAddressGroup;
import io.grpc.NameResolver;
import io.grpc.Status;
import io.grpc.StatusOr;
import org.springframework.cloud.client.ServiceInstance;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;

final class DiscoveryClientNameResolver extends NameResolver {

    private final String serviceName;
    private final DiscoveryClient discoveryClient;
    private final Executor executor;
    private final Executor synchronizationContext;
    private Listener2 listener;
    private boolean resolving;
    private boolean refreshPending;
    private boolean shutdown;

    DiscoveryClientNameResolver(
            String serviceName,
            DiscoveryClient discoveryClient,
            Executor executor,
            Executor synchronizationContext
    ) {
        this.serviceName = serviceName;
        this.discoveryClient = discoveryClient;
        this.executor = executor;
        this.synchronizationContext = synchronizationContext;
    }

    @Override
    public String getServiceAuthority() {
        return serviceName;
    }

    @Override
    public synchronized void start(Listener2 listener) {
        this.listener = listener;
        refresh();
    }

    @Override
    public synchronized void refresh() {
        if (shutdown || listener == null) {
            return;
        }
        if (resolving) {
            refreshPending = true;
            return;
        }
        resolving = true;
        try {
            executor.execute(() -> {
                var result = lookup();
                synchronizationContext.execute(() -> publish(result));
            });
        } catch (RejectedExecutionException ex) {
            resolving = false;
            listener.onError(Status.UNAVAILABLE.withDescription("Discovery executor unavailable"));
        }
    }

    private synchronized void publish(StatusOr<List<EquivalentAddressGroup>> result) {
        resolving = false;
        if (shutdown) {
            return;
        }
        if (refreshPending) {
            refreshPending = false;
            refresh();
        } else if (result.hasValue()) {
            listener.onResult2(ResolutionResult.newBuilder().setAddressesOrError(result).build());
        } else {
            listener.onError(result.getStatus());
        }
    }

    private StatusOr<List<EquivalentAddressGroup>> lookup() {
        List<EquivalentAddressGroup> addresses = new ArrayList<>();
        try {
            for (ServiceInstance instance : discoveryClient.getInstances(serviceName)) {
                var metadata = instance.getMetadata();
                String port = metadata == null ? null : metadata.get("gRPC_port");
                if (port == null || !port.matches("[0-9]{1,5}")) {
                    continue;
                }
                int number = Integer.parseInt(port);
                String host = instance.getHost();
                if (number > 0 && number <= 65535 && host != null && !host.isBlank()) {
                    addresses.add(new EquivalentAddressGroup(new InetSocketAddress(host, number)));
                }
            }
        } catch (RuntimeException ex) {
            return StatusOr.fromStatus(
                    Status.UNAVAILABLE.withDescription("Discovery lookup failed for " + serviceName)
            );
        }
        if (addresses.isEmpty()) {
            return StatusOr.fromStatus(
                    Status.UNAVAILABLE.withDescription("No gRPC instances registered for " + serviceName)
            );
        }
        return StatusOr.fromValue(addresses);
    }

    @Override
    public synchronized void shutdown() {
        shutdown = true;
        listener = null;
    }
}
