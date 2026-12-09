package com.elfmcys.yesstevemodel.client.renderer;

import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerPreviewViewTest {
    @Test
    void paperdollAndPortraitDoNotChangeTheWorldView() {
        var world = new AvatarRenderState();
        var paperdoll = new AvatarRenderState();
        var portrait = new AvatarRenderState();
        portrait.bodyRot = 35;
        portrait.xRot = -12;
        portrait.yRot = 18;
        PlayerPreviewView.registerPortrait(portrait);
        PlayerPreviewView.registerPaperdoll(paperdoll);

        assertTrue(PlayerPreviewView.isPaperdoll(paperdoll));
        assertTrue(PlayerPreviewView.isGuiPreview(paperdoll));
        assertNull(PlayerPreviewView.portraitRotation(paperdoll));
        assertFalse(PlayerPreviewView.isPaperdoll(portrait));
        assertTrue(PlayerPreviewView.isGuiPreview(portrait));
        assertEquals(new PlayerPreviewView.Rotation(35, -12, 18), PlayerPreviewView.portraitRotation(portrait));
        assertFalse(PlayerPreviewView.isPaperdoll(world));
        assertFalse(PlayerPreviewView.isGuiPreview(world));
        assertNull(PlayerPreviewView.portraitRotation(world));
    }

    @Test
    void paperdollCancelsModelYawEvenWhenTheRidingStateUsesADifferentYaw() {
        var state = new AvatarRenderState();
        state.bodyRot = -45.0f;
        float modelYaw = 80.0f;
        float configuredYaw = 15.0f;
        assertEquals(0.0f, PlayerPreviewView.paperdollYawCorrection(state, modelYaw));
        PlayerPreviewView.registerPortrait(state);
        assertEquals(0.0f, PlayerPreviewView.paperdollYawCorrection(state, modelYaw));
        PlayerPreviewView.registerPaperdoll(state);
        float netYaw = (state.bodyRot + configuredYaw - 180.0f)
                + PlayerPreviewView.paperdollYawCorrection(state, modelYaw) + (180.0f - modelYaw);
        assertEquals(configuredYaw, netYaw);
        assertEquals(-45.0f, state.bodyRot);
    }
}
