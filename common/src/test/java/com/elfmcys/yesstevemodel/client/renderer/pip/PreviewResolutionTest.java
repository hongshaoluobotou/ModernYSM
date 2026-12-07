package com.elfmcys.yesstevemodel.client.renderer.pip;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PreviewResolutionTest {
    @Test
    void scalesActualTextureDimensions() {
        assertEquals(800, YsmPreviewRenderer.textureSize(800, 100));
        assertEquals(600, YsmPreviewRenderer.textureSize(800, 75));
        assertEquals(400, YsmPreviewRenderer.textureSize(800, 50));
        assertEquals(200, YsmPreviewRenderer.textureSize(800, 25));
        assertEquals(1, YsmPreviewRenderer.textureSize(1, 25));
    }
}
