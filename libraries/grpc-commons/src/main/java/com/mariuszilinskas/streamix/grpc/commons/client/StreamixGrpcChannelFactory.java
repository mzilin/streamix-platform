package com.mariuszilinskas.streamix.grpc.commons.client;

import com.mariuszilinskas.streamix.catalog.StreamixService;
import io.grpc.Channel;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Reuses one Spring-managed channel per destination in the application context.
 */
public final class StreamixGrpcChannelFactory {

    private final Map<StreamixService, Channel> channels = new EnumMap<>(StreamixService.class);
    private final Function<StreamixService, Channel> createChannel;

    public StreamixGrpcChannelFactory(Map<StreamixService, Channel> channels) {
        this(Map.copyOf(channels)::get);
    }

    public StreamixGrpcChannelFactory(Function<StreamixService, Channel> createChannel) {
        this.createChannel = createChannel;
    }

    // Spring gRPC's factory records created channels in a shared list for shutdown.
    public synchronized Channel get(StreamixService target) {
        Channel channel = channels.computeIfAbsent(target, createChannel);
        if (channel == null) {
            throw new IllegalStateException("Missing gRPC channel for " + target.id());
        }
        return channel;
    }

}
