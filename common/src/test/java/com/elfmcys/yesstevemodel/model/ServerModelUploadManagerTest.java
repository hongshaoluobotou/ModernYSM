package com.elfmcys.yesstevemodel.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ServerModelUploadManagerTest {
    @Test
    void acceptsOnlyCompleteAlignedChunks() {
        assertTrue(ServerModelUploadManager.isValidChunk(64_010, 0, 32_000));
        assertTrue(ServerModelUploadManager.isValidChunk(64_010, 32_000, 32_000));
        assertTrue(ServerModelUploadManager.isValidChunk(64_010, 64_000, 10));
        assertFalse(ServerModelUploadManager.isValidChunk(64_010, 1, 32_000));
        assertFalse(ServerModelUploadManager.isValidChunk(64_010, 0, 1));
        assertFalse(ServerModelUploadManager.isValidChunk(64_010, 64_000, 11));
    }

    @Test
    void rejectsOverflowAndEmptyRanges() {
        assertFalse(ServerModelUploadManager.isValidChunk(64_010, Integer.MAX_VALUE, 32_000));
        assertFalse(ServerModelUploadManager.isValidChunk(64_010, -1, 32_000));
        assertFalse(ServerModelUploadManager.isValidChunk(64_010, 64_010, 0));
        assertFalse(ServerModelUploadManager.isValidChunk(0, 0, 0));
    }
}
