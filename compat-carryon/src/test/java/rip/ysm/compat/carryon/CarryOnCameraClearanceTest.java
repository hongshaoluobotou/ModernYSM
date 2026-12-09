package rip.ysm.compat.carryon;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarryOnCameraClearanceTest {
    @Test
    void rejectsLargeAttachmentsThatReachTheCameraDespiteAValidGrip() {
        var forward = new Vector3f(0, 0, -1);
        var pose = new Matrix4f().translation(0, -0.7f, -0.55f).scale(0.7f);
        assertFalse(CarryOnCameraClearance.hasClearance(pose, forward, CarryOnCameraClearance.entityBounds(0.9f, 1.3f), true));
        assertTrue(CarryOnCameraClearance.hasClearance(pose, forward, CarryOnCameraClearance.entityBounds(0.3f, 0.4f), true));
    }

    @Test
    void measuresTheNearestEdgeAfterRotationAndCameraPitch() {
        var pose = new Matrix4f().translation(0, -0.8f, -0.75f).rotateY((float) Math.PI / 4).scale(0.6f);
        var bounds = new CarryOnCameraClearance.Bounds(0, 0, 0, 0.4f, 0.4f, 0.4f);
        assertTrue(CarryOnCameraClearance.hasClearance(pose, new Vector3f(0, 0, -1), bounds, true));
        assertFalse(CarryOnCameraClearance.hasClearance(pose, new Vector3f(0, 1, -1).normalize(), bounds, true));
    }

    @Test
    void usesItemModelDepthInsteadOfItsWidth() {
        var item = new ItemStackRenderState();
        // visitExtents 会应用物品模型的 -0.5 居中变换。
        item.newLayer().setExtents(() -> new Vector3fc[]{new Vector3f(0.4f, 0.3f, -0.3f), new Vector3f(0.6f, 0.7f, 1.3f)});
        var bounds = CarryOnCameraClearance.itemBounds(item);
        var pose = new Matrix4f().translation(0, 0, -0.95f);
        var forward = new Vector3f(0, 0, -1);
        assertFalse(CarryOnCameraClearance.hasClearance(pose, forward, bounds, true));
        pose.rotateY((float) Math.PI / 2);
        assertTrue(CarryOnCameraClearance.hasClearance(pose, forward, bounds, true));
    }

    @Test
    void clearsTheFinalFallbackPoseAfterScriptTransform() {
        var forward = new Vector3f(1, 0, -1).normalize();
        var pose = new PoseStack();
        pose.translate(0, -0.5f, -0.1f);
        pose.mulPose(new Matrix4f().rotateY(0.7f));
        pose.scale(0.8f, 1.2f, 0.7f);
        var bounds = new CarryOnCameraClearance.Bounds(0, 0.8f, 0, 0.5f, 0.8f, 1.4f);
        assertFalse(CarryOnCameraClearance.hasClearance(pose.last().pose(), forward, bounds, true));
        assertTrue(CarryOnCameraClearance.clearFallback(pose, bounds, forward));
        assertTrue(CarryOnCameraClearance.hasClearance(pose.last().pose(), forward, bounds, true));
    }

    @Test
    void requiresMoreRoomToReenterTheBodyGrip() {
        var forward = new Vector3f(0, 0, -1);
        var pose = new Matrix4f().translation(0, 0, -0.5f);
        var bounds = new CarryOnCameraClearance.Bounds(0, 0, 0, 0.1f, 0.1f, 0.2f);
        assertTrue(CarryOnCameraClearance.hasClearance(pose, forward, bounds, true));
        assertFalse(CarryOnCameraClearance.hasClearance(pose, forward, bounds, false));
    }
}
