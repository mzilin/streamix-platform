package com.mariuszilinskas.streamix.catalog;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class StreamixServiceTest {

    @Test
    void serviceIdsRoundTripExactly() {
        // Act & Assert
        for (var service : StreamixService.values()) {
            assertSame(service, StreamixService.fromId(service.id()));
            assertNotNull(service.cluster());
        }
        assertThrows(IllegalArgumentException.class, () -> StreamixService.fromId("AUTH_IDENTITY"));
        assertThrows(IllegalArgumentException.class, () -> StreamixService.fromId("unknown"));
        assertThrows(IllegalArgumentException.class, () -> StreamixService.fromId(null));
    }

}
