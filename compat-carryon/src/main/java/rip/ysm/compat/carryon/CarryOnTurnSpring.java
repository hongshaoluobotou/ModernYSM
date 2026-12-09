package rip.ysm.compat.carryon;

import net.minecraft.util.Mth;

/** 搬运物相对躯干的偏航回弹，单位为度。 */
final class CarryOnTurnSpring {
    private static final float MAX_ANGLE = 24;
    private float previous;
    private float angle;
    private float velocity;

    void step(float oldBodyYaw, float bodyYaw) {
        previous = angle;
        // 模型根节点按 180° - bodyYaw 旋转；局部正角抵消这一帧的躯干转向。
        angle = Math.clamp(angle + Mth.wrapDegrees(bodyYaw - oldBodyYaw), -MAX_ANGLE, MAX_ANGLE);
        velocity = (velocity - angle * 0.27f) * 0.69f;
        angle = Math.clamp(angle + velocity, -MAX_ANGLE, MAX_ANGLE);
    }

    float sample(float partialTick) {
        return Mth.lerp(Math.clamp(partialTick, 0, 1), previous, angle);
    }

    void reset() {
        previous = angle = velocity = 0;
    }
}
