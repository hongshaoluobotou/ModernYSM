package rip.ysm.compat.carryon;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** 客户端 tick 写入，所有视图只读取插值结果。 */
final class CarryOnMotion {
    record Sample(Vector3f offset, float turnAngle) {}

    private final Vector3f previous = new Vector3f();
    private final Vector3f offset = new Vector3f();
    private final Vector3f velocity = new Vector3f();
    private final CarryOnTurnSpring turnSpring = new CarryOnTurnSpring();
    private int tick;
    private Vec3 position;
    private Vec3 movement = Vec3.ZERO;
    private float verticalDrive;
    private float yaw;

    void advance(int currentTick, Vec3 pos, float bodyYaw) {
        int elapsed = currentTick - tick;
        if (position == null || elapsed < 0 || elapsed > 4 || pos.distanceToSqr(position) > 4) {
            previous.zero();
            offset.zero();
            velocity.zero();
            movement = Vec3.ZERO;
            verticalDrive = 0;
            turnSpring.reset();
        } else if (elapsed == 0) {
            return;
        } else {
            Vec3 nextMovement = pos.subtract(position).scale(1.0 / elapsed);
            Vec3 acceleration = nextMovement.subtract(movement);
            float turn = Mth.wrapDegrees(bodyYaw - yaw) / elapsed;
            turnSpring.step(yaw, bodyYaw);
            Vector3f drive = new Vector3f((float) acceleration.x, (float) acceleration.y, (float) acceleration.z)
                    .rotateY((bodyYaw - 180) * Mth.DEG_TO_RAD);
            // 分散起跳和落地集中在一个 tick 的冲击。
            verticalDrive = Mth.lerp(0.5f, verticalDrive, Math.clamp(-0.34f * drive.y, -0.12f, 0.12f));
            drive.mul(-0.32f, 0, -0.32f);
            drive.y = verticalDrive;
            drive.x -= turn * 0.0015f;
            previous.set(offset);
            velocity.fma(-0.34f, offset).add(drive).mul(0.63f);
            offset.add(velocity).set(Math.clamp(offset.x, -0.12f, 0.12f),
                    Math.clamp(offset.y, -0.17f, 0.17f), Math.clamp(offset.z, -0.10f, 0.10f));
            movement = nextMovement;
        }
        position = pos;
        yaw = bodyYaw;
        tick = currentTick;
    }

    Sample sample(float partialTick) {
        return new Sample(new Vector3f(previous).lerp(offset, Math.clamp(partialTick, 0, 1)),
                turnSpring.sample(partialTick));
    }
}
