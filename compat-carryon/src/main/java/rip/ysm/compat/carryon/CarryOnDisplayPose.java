package rip.ysm.compat.carryon;

import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** 只规范化本次展示状态；不改 Carry On 缓存实体的头身姿态。 */
final class CarryOnDisplayPose {
    private CarryOnDisplayPose() {}

    static void prepare(EntityRenderState state, int light) {
        state.nameTag = state.scoreText = null;
        state.leashStates = null;
        state.lightCoords = light;
        if (state instanceof LivingEntityRenderState living) {
            // 朝向由搬运物矩阵决定，不继承搬起时的视线和受击闪红。
            living.bodyRot = living.yRot = living.xRot = 0;
            living.hasRedOverlay = living.deathTime > 0;
        }
    }
}
