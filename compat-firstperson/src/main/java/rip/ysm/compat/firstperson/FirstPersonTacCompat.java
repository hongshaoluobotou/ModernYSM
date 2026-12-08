package rip.ysm.compat.firstperson;

import com.elfmcys.yesstevemodel.client.bridge.RenderBridge;
import dev.tr7zw.firstperson.access.LivingEntityRenderStateAccess;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import rip.ysm.compat.gun.tacz.TacCompat;

import java.lang.reflect.Proxy;

/** 只在本地世界身体提取期间接力，不改写 FPM 的全局 activation handler 列表。 */
public final class FirstPersonTacCompat {
    private static final String TACZ_HANDLER_OWNER = "com.tacz.guns.compat.firstperson.FirstPersonAnimationCompat";
    private static final ThreadLocal<LocalPlayer> BODY_PLAYER = new ThreadLocal<>();

    private FirstPersonTacCompat() {
    }

    public static void extract(Camera camera, Runnable original) {
        var previous = BODY_PLAYER.get();
        var player = Minecraft.getInstance().player;
        if (FirstPersonCompat.isLoaded() && player != null && !player.isSpectator()
                && camera.entity() == player && !camera.isDetached()
                && !RenderBridge.preview && !RenderBridge.extraPlayer && TacCompat.shouldUseTaczRenderer()) {
            BODY_PLAYER.set(player);
        } else {
            BODY_PLAYER.remove();
        }
        try {
            original.run();
        } finally {
            if (previous == null) BODY_PLAYER.remove();
            else BODY_PLAYER.set(previous);
        }
    }

    public static boolean permitsBodyDespiteGuard(Object handler) {
        return permitsBodyDespiteGuard(BODY_PLAYER.get() != null, handler);
    }

    static boolean permitsBodyDespiteGuard(boolean worldBody, Object handler) {
        // TaCZ 1.1.8 用自家 lambda 创建动态代理；用实际归属识别，不按显示文本猜测。
        return worldBody && Proxy.isProxyClass(handler.getClass())
                && TACZ_HANDLER_OWNER.equals(Proxy.getInvocationHandler(handler).getClass().getNestHost().getName());
    }

    public static void hideConflictingArms(Entity entity, AvatarRenderState state) {
        if (entity == BODY_PLAYER.get()
                && state instanceof LivingEntityRenderStateAccess access && access.isCameraEntity()) {
            // YSM 的骨骼和持物层共用手臂标志；不改游泳躯干标志。
            access.setHideArms(true);
            // 原版持物层在 FPM 的低头分支可能忽略双臂标志。只清这份世界身体的物品绘制状态，
            // 不改实体物品或 TaCZ 自己的第一人称状态。
            state.leftHandItemState.clear();
            state.rightHandItemState.clear();
        }
    }
}
