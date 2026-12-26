package com.mariuszilinskas.streamix.grpc.commons.discovery;

import io.grpc.NameResolver;
import io.grpc.NameResolverProvider;
import io.grpc.NameResolverRegistry;
import org.springframework.cloud.client.discovery.DiscoveryClient;

import java.net.URI;

public final class DiscoveryClientNameResolverProvider extends NameResolverProvider implements AutoCloseable {

    static final String SCHEME = "discovery";

    private final DiscoveryClient discoveryClient;

    public DiscoveryClientNameResolverProvider(DiscoveryClient discoveryClient) {
        this.discoveryClient = discoveryClient;
    }

    @Override
    public NameResolver newNameResolver(URI targetUri, NameResolver.Args args) {
        if (!SCHEME.equals(targetUri.getScheme())) {
            return null;
        }
        String path = targetUri.getPath();
        if (targetUri.getAuthority() != null || path == null || !path.matches("/[a-z0-9-]+")) {
            return null;
        }
        return new DiscoveryClientNameResolver(
                path.substring(1),
                discoveryClient,
                args.getOffloadExecutor(),
                args.getSynchronizationContext()
        );
    }

    @Override
    public String getDefaultScheme() {
        return SCHEME;
    }

    @Override
    protected boolean isAvailable() {
        return true;
    }

    @Override
    protected int priority() {
        return 4;
    }

    @Override
    public void close() {
        NameResolverRegistry.getDefaultRegistry().deregister(this);
    }

}
