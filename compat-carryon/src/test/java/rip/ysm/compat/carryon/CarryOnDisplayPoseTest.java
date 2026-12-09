package rip.ysm.compat.carryon;

import net.minecraft.client.renderer.entity.state.CowRenderState;
import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CarryOnDisplayPoseTest {
    @Test
    void cowIgnoresExtractedHeadAndBodyYawAndHurtFlash() {
        for (float yaw : new float[]{-55, 0, 80}) {
            var cow = new CowRenderState();
            cow.bodyRot = 70;
            cow.yRot = yaw;
            cow.xRot = -22;
            cow.hasRedOverlay = true;
            cow.isBaby = true;
            cow.nameTag = Component.literal("牛");
            cow.scoreText = Component.literal("42");
            cow.leashStates = List.of();

            CarryOnDisplayPose.prepare(cow, 123);

            assertEquals(0.0f, cow.bodyRot);
            assertEquals(0.0f, cow.yRot);
            assertEquals(0.0f, cow.xRot);
            assertFalse(cow.hasRedOverlay);
            assertTrue(cow.isBaby);
            assertNull(cow.nameTag);
            assertNull(cow.scoreText);
            assertNull(cow.leashStates);
            assertEquals(123, cow.lightCoords);
        }
    }
}
