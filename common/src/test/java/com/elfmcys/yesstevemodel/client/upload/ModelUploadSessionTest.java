package com.elfmcys.yesstevemodel.client.upload;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ModelUploadSessionTest {
    @Test
    void repeatedScreenInitializationDoesNotLeakListeners() {
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        ModelUploadSession.Listener listener = session -> calls.incrementAndGet();
        ModelUploadSession.addListener(listener);
        ModelUploadSession.addListener(listener);
        ModelUploadSession.onDisconnect();
        assertEquals(1, calls.get());
        ModelUploadSession.removeListener(listener);
        ModelUploadSession.onDisconnect();
        assertEquals(1, calls.get());
    }

    @Test
    void disconnectClearsServerSpecificLimits() {
        ModelUploadSession.onStartAck(0, (byte) 6, 32_000, 1024, 1, "");
        assertTrue(ModelUploadSession.hasServerLimits());
        assertEquals(1024, ModelUploadSession.getLastMaxTotalBytes());
        ModelUploadSession.onDisconnect();
        assertFalse(ModelUploadSession.hasServerLimits());
        assertNull(ModelUploadSession.getInstance());
        assertEquals(16777216, ModelUploadSession.getLastMaxTotalBytes());
        assertEquals(4, ModelUploadSession.getLastChunksPerTick());
    }
}
