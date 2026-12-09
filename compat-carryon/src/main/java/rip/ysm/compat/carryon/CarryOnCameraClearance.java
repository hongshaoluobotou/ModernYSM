package rip.ysm.compat.carryon;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** 世界实体提交以相机为原点；把附件包围盒投影到相机前向，检查最近边而非握点。 */
final class CarryOnCameraClearance {
    private static final float MIN_CLEARANCE = 0.25f;
    private static final float REENTER_CLEARANCE = 0.35f;

    private CarryOnCameraClearance() {}

    record Bounds(float x, float y, float z, float rx, float ry, float rz) {
        float nearestDepth(Matrix4fc pose, Vector3fc axis) {
            var center = pose.transformPosition(new Vector3f(x, y, z));
            return center.dot(axis) - radius(pose, axis);
        }

        private float radius(Matrix4fc pose, Vector3fc axis) {
            return rx * projectedAxis(axis, pose.m00(), pose.m01(), pose.m02())
                    + ry * projectedAxis(axis, pose.m10(), pose.m11(), pose.m12())
                    + rz * projectedAxis(axis, pose.m20(), pose.m21(), pose.m22());
        }
    }

    static Bounds entityBounds(float width, float height) {
        // 原版未公开实际渲染几何的范围；以碰撞箱作保守估算，并给四肢和头饰留余量。
        return new Bounds(0, height * 0.5f, 0, width * 0.85f, height * 0.65f, width * 0.85f);
    }

    static Bounds itemBounds(ItemStackRenderState item) {
        var min = new Vector3f(Float.POSITIVE_INFINITY);
        var max = new Vector3f(Float.NEGATIVE_INFINITY);
        item.visitExtents(point -> {
            if (point.isFinite()) {
                min.min(point);
                max.max(point);
            }
        });
        if (!min.isFinite() || !max.isFinite() || min.equals(max)) return new Bounds(0, 0, 0, 0.5f, 0.5f, 0.5f);
        var center = new Vector3f(min).lerp(max, 0.5f);
        var radius = max.sub(min).mul(0.5f);
        return new Bounds(center.x, center.y, center.z, radius.x, radius.y, radius.z);
    }

    static boolean hasClearance(Matrix4fc pose, Vector3fc forward, Bounds bounds, boolean wasUsingGrip) {
        float min = wasUsingGrip ? MIN_CLEARANCE : REENTER_CLEARANCE;
        return bounds.nearestDepth(pose, forward) >= Math.max(min, projectedRadius(pose, bounds, forward) + (wasUsingGrip ? 0 : 0.1f));
    }

    static boolean clearFallback(PoseStack pose, Bounds bounds) {
        return clearFallback(pose, bounds, Minecraft.getInstance().gameRenderer.mainCamera().forwardVector());
    }

    static boolean clearFallback(PoseStack pose, Bounds bounds, Vector3fc forward) {
        var matrix = pose.last().pose();
        float depth = bounds.nearestDepth(matrix, forward);
        // 净空还要随附件投影尺寸增长，避免虽未穿过近裁面、却占满整个画面。
        float target = Math.max(0.5f, 1.5f * projectedRadius(matrix, bounds, forward));
        if (!Float.isFinite(depth) || !Float.isFinite(target)) return false;
        if (depth < target) {
            var offset = new Matrix4f(matrix).invert().transformDirection(new Vector3f(forward).mul(target - depth + 0.001f));
            if (!offset.isFinite()) return false;
            pose.translate(offset.x, offset.y, offset.z);
        }
        return bounds.nearestDepth(matrix, forward) >= target;
    }

    private static float projectedRadius(Matrix4fc pose, Bounds bounds, Vector3fc forward) {
        var right = new Vector3f(forward).cross(0, 1, 0);
        if (right.lengthSquared() < 0.0001f) right.set(1, 0, 0);
        right.normalize();
        var up = right.cross(forward, new Vector3f()).normalize();
        return Math.max(bounds.radius(pose, right), bounds.radius(pose, up));
    }

    private static float projectedAxis(Vector3fc forward, float x, float y, float z) {
        return Math.abs(forward.x() * x + forward.y() * y + forward.z() * z);
    }
}
