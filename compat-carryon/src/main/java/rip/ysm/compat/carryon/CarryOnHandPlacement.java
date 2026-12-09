package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.capability.PlayerCapability;
import com.elfmcys.yesstevemodel.client.bridge.RenderBridge;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.google.common.collect.MapMaker;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3f;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import rip.ysm.compat.firstperson.FirstPersonCompat;

import java.util.List;
import java.util.Map;
import java.util.Objects;

final class CarryOnHandPlacement {
    private static final Map<AvatarRenderState, Boolean> SUBMITTED = new MapMaker().weakKeys().makeMap();
    private static final Map<Player, TrackedCarry> MOTION = new MapMaker().weakKeys().makeMap();
    private CarryOnHandPlacement() {
    }

    static boolean consumeSubmission(AvatarRenderState state) {
        return SUBMITTED.remove(state) != null;
    }

    static void retainTrackedPlayers(List<? extends Player> players) {
        MOTION.keySet().removeIf(player -> player.isRemoved() || !players.contains(player));
    }

    static void stopTracking(Player player) {
        MOTION.remove(player);
    }

    static void tickPlayer(Player player, CarryOnData data) {
        if (!supportsHandPlacement(player, data)) {
            MOTION.remove(player);
            return;
        }
        var cap = PlayerCapability.get(player).orElse(null);
        if (cap == null || !cap.isModelActive()) {
            MOTION.remove(player);
            return;
        }
        var model = cap.getModelAssembly();
        BlockState block = data.isCarrying(CarryOnData.CarryType.BLOCK) ? data.getBlock() : null;
        CompoundTag content = data.getContentNbt();
        TrackedCarry tracked = MOTION.get(player);
        if (tracked == null || !tracked.matches(model, data.getType(), block, content)) {
            tracked = new TrackedCarry(model, data.getType(), block, content == null ? null : content.copy(), new CarryOnMotion());
            MOTION.put(player, tracked);
        }
        tracked.motion.advance(player.tickCount, player.position(), player.yBodyRot);
    }

    static void clearClientState() {
        MOTION.clear();
        SUBMITTED.clear();
    }

    private static boolean supportsHandPlacement(Player player, CarryOnData data) {
        return supportsHandPlacement(player.getPose(), data.isCarrying(CarryOnData.CarryType.BLOCK)
                || data.isCarrying(CarryOnData.CarryType.ENTITY), data.getActiveScript().isPresent());
    }

    static boolean supportsHandPlacement(Pose pose, boolean hasAttachment, boolean scripted) {
        // 飞行改变的是求值后的骨骼位置，而不是握点是否可用。所有身体视图用同一规则。
        return hasAttachment && !scripted && pose != Pose.SWIMMING;
    }

    static Runnable submitAttachmentAndApplyPose(Player player, AnimatedGeoModel model, PoseStack pose,
                                                  SubmitNodeCollector collector, AvatarRenderState state,
                                                  int light, float partialTick, boolean visible) {
        if (state == null || collector == null || RenderBridge.preview) return null;
        boolean firstPerson = CarryOnCompat.isLocalFirstPersonWorld(player, state);
        if (firstPerson) {
            // 第一人称身体已经包含相机偏移和飞行旋转，握点必须使用这份矩阵。
            // 如果手臂由 HUD 手部管线绘制，则仍保留独立的回退提交。
            if (!FirstPersonCompat.isFirstPersonBodyState(state)) return null;
            var visibility = FirstPersonCompat.bodyVisibility(state);
            if (visibility.hideLeftArm() || visibility.hideRightArm()) return null;
        }

        if (!visible || state.isInvisibleToPlayer) return null;
        if (model.leftHandBones().isEmpty() || model.rightHandBones().isEmpty()) return null;

        CarryOnAttachmentRenderer.PreparedAttachment attachment;
        CarryOnMotion.Sample motion;
        CarryOnArm left, right;
        Vector3f leftHand, rightHand;
        try {
            CarryOnData data = CarryOnDataManager.getCarryData(player);
            if (!supportsHandPlacement(player, data)) return null;
            left = new CarryOnArm(model.leftHandBones(), "Left");
            right = new CarryOnArm(model.rightHandBones(), "Right");
            leftHand = left.hand();
            rightHand = right.hand();
            if (!leftHand.isFinite() || !rightHand.isFinite() || leftHand.distanceSquared(rightHand) < 0.0001f) return null;
            attachment = CarryOnAttachmentRenderer.prepareAttachment(player, data, collector, light, Minecraft.getInstance());
            if (attachment == null) return null;
            TrackedCarry tracked = MOTION.get(player);
            var cap = PlayerCapability.get(player).orElse(null);
            boolean matches = tracked != null && cap != null
                    && tracked.matches(cap.getModelAssembly(), data.getType(), attachment.blockState(), data.getContentNbt());
            motion = matches ? tracked.motion.sample(partialTick) : null;
        } catch (RuntimeException e) {
            CarryOnRenderErrors.Stage.PREPARE.warn(e);
            return null; // 尚未提交，可以走原版搬运层。
        }
        float width = attachment.width(), height = attachment.height();
        if (!(width > 0 && height > 0 && Float.isFinite(width) && Float.isFinite(height))) return null;

        boolean block = attachment.blockState() != null;
        Vector3f support = new Vector3f(leftHand).lerp(rightHand, 0.5f);
        // 以原动画的抱持高度为基准，把物体的近侧边放在掌上，避免大物体与躯干相交。
        float halfGrip = width * (block ? 0.43f : 0.38f);
        float gripDepth = width * (block ? 0.28f : 0.18f);
        Vector3f offset = motion == null ? new Vector3f() : motion.offset();
        float turnAngle = motion == null ? 0 : motion.turnAngle();
        // 两个握点和搬运物围绕同一个托举中心转动，不让物体转了、双手却留在原位。
        Vector3f gripAxis = new Vector3f(halfGrip, 0, 0).rotateY(turnAngle * Mth.DEG_TO_RAD);
        Vector3f leftTarget = new Vector3f(support).add(gripAxis);
        Vector3f rightTarget = new Vector3f(support).sub(gripAxis);
        // 短臂模型起跳/落地时，用同一个可达位移带动双手与物体，而不是各自硬截断。
        offset.mul(Math.min(left.limitOffset(leftTarget, offset), right.limitOffset(rightTarget, offset)));
        support.add(offset);
        leftTarget.add(offset);
        rightTarget.add(offset);
        Runnable restoreLeft = null, restoreRight = null;
        boolean keepPose = false;
        try {
            restoreLeft = left.aim(leftTarget, 1);
            restoreRight = right.aim(rightTarget, -1);
            if (restoreLeft == null || restoreRight == null) {
                restoreArms(restoreLeft, restoreRight);
                restoreLeft = restoreRight = null;
                // 不认识臂骨时只跟随双手，不施加手无法跟随的弹簧偏移。
                support.set(leftHand).lerp(rightHand, 0.5f);
                turnAngle = 0;
            } else {
                // IK 可能按臂长截断目标。用实际掌心，而不是不可达的目标中心摆放物体。
                support.set(left.hand()).lerp(right.hand(), 0.5f);
            }
            PoseStack objectPose = new PoseStack();
            objectPose.last().set(pose.last());
            objectPose.translate(support.x, support.y, support.z);
            objectPose.rotateDegrees(Axis.YP, turnAngle);
            objectPose.translate(0, 0, -gripDepth);
            // 物品原点在中央，生物在脚底；两者分别对齐到掌上的握点。
            objectPose.translate(0, height * (block ? 0.5f : -0.22f), 0);
            objectPose.rotateDegrees(Axis.YP, attachment.yaw());
            float scale = attachment.scale();
            objectPose.scale(scale, scale, scale);
            if (firstPerson) {
                var camera = Minecraft.getInstance().gameRenderer.mainCamera();
                if (!CarryOnCameraClearance.hasClearance(objectPose.last().pose(), camera.forwardVector(),
                        attachment.bounds(), CarryOnCompat.wasUsingFirstPersonGrip())) return null;
            }
            // 第三方提交可能先写入一部分节点再抛异常；不再重复调用原版层。
            SUBMITTED.put(state, Boolean.TRUE);
            if (firstPerson) CarryOnCompat.markFirstPersonBodySubmitted();
            attachment.submit().accept(objectPose);
            keepPose = true;
            Runnable leftRestore = restoreLeft, rightRestore = restoreRight;
            return leftRestore == null ? null : () -> restoreArms(leftRestore, rightRestore);
        } catch (RuntimeException e) {
            (SUBMITTED.containsKey(state) ? CarryOnRenderErrors.Stage.SUBMIT : CarryOnRenderErrors.Stage.PREPARE).warn(e);
            return null;
        } finally {
            if (!keepPose) restoreArms(restoreLeft, restoreRight);
        }
    }

    private static void restoreArms(Runnable left, Runnable right) {
        try {
            if (left != null) left.run();
        } finally {
            if (right != null) right.run();
        }
    }

    private record TrackedCarry(ModelAssembly model, CarryOnData.CarryType type, BlockState block,
                                CompoundTag content, CarryOnMotion motion) {
        boolean matches(ModelAssembly model, CarryOnData.CarryType type, BlockState block, CompoundTag content) {
            return this.model == model && this.type == type && this.block == block && Objects.equals(this.content, content);
        }
    }
}
