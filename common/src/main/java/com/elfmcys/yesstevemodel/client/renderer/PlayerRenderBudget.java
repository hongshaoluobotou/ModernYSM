package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/** 为同一世界帧的动画求值提供统一的相机位置与时间。 */
public final class PlayerRenderBudget {
    private static long frame;
    private static long frameTime;
    private static net.minecraft.world.phys.Vec3 cameraPosition;

    private PlayerRenderBudget() {}

    public static void beginFrame() {
        frame++;
        frameTime = System.nanoTime();
        Minecraft mc = Minecraft.getInstance();
        cameraPosition = mc.gameRenderer.mainCamera().position();
    }

    public static long frame() { return frame; }
    public static long frameTime() { return frameTime; }

    public static int animationRate(Entity entity) {
        if (!(entity instanceof Player player) || PlayerPreviewEntity.isPreviewPlayer(player)
                || GeneralConfig.ANIMATION_LOD == null) return 0;
        var mode = GeneralConfig.ANIMATION_LOD.get();
        if (mode == GeneralConfig.AnimationLod.OFF) return 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || player == mc.player || player == mc.getCameraEntity()) return 0;
        return animationRate(mode, distanceSquared(player));
    }

    private static double distanceSquared(Player player) {
        var position = cameraPosition;
        return position == null ? Minecraft.getInstance().player.distanceToSqr(player) : position.distanceToSqr(player.position());
    }

    public static int animationRate(GeneralConfig.AnimationLod mode, double squaredDistance) {
        if (mode == GeneralConfig.AnimationLod.OFF || squaredDistance <= 64) return 0;
        if (mode == GeneralConfig.AnimationLod.BALANCED) {
            return squaredDistance <= 256 ? 30 : squaredDistance <= 1024 ? 20 : squaredDistance <= 4096 ? 10 : 5;
        }
        return squaredDistance <= 256 ? 20 : squaredDistance <= 1024 ? 10 : 5;
    }
}
