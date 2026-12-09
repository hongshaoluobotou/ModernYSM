package rip.ysm.compat.firstperson;

import com.elfmcys.yesstevemodel.capability.PlayerCapability;
import com.elfmcys.yesstevemodel.client.bridge.RenderBridge;
import com.elfmcys.yesstevemodel.client.compat.CompatWarning;
import com.elfmcys.yesstevemodel.client.renderer.PlayerBodyVisibility;
import com.elfmcys.yesstevemodel.client.renderer.PlayerAttachmentRenderBridge;
import com.elfmcys.yesstevemodel.client.renderer.PlayerPreviewView;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import dev.tr7zw.firstperson.access.LivingEntityRenderStateAccess;
import dev.tr7zw.firstperson.api.FirstPersonAPI;
import dev.tr7zw.firstperson.api.PlayerOffsetHandler;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import rip.ysm.api.PlatformAPI;

public final class FirstPersonCompat {
    private static boolean loaded;
    private static volatile float viewAnchorHeight = 1.5f;
    private static final CompatWarning BODY_STATE_WARNING = new CompatWarning("First-person Model", "body render state");

    private FirstPersonCompat() {
    }

    public static void init() {
        if (!loaded && PlatformAPI.isModLoaded("firstperson")) {
            Api.registerOffsetHandler();
            loaded = true;
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static boolean isFirstPersonActive() {
        if (!loaded || RenderBridge.preview || RenderBridge.extraPlayer) return false;
        try {
            return Api.isRenderingPlayer();
        } catch (RuntimeException e) {
            BODY_STATE_WARNING.warn(e);
            return false;
        }
    }

    public static boolean shouldHideHead() {
        return isFirstPersonActive();
    }

    /** 与对应加载器的 FPM 逐手取消条件一致；不以世界身体正在提交为前提。 */
    public static boolean shouldSuppressHandBackground(float viewPitch) {
        return loaded && Api.shouldSuppressHandBackground(viewPitch);
    }

    /** 从已提取的世界渲染状态取标志，不依赖此时是否正在提交。 */
    public static boolean isFirstPersonBodyState(AvatarRenderState state) {
        if (!loaded) return false;
        try {
            return Api.isCameraEntity(state);
        } catch (RuntimeException e) {
            BODY_STATE_WARNING.warn(e);
            return false;
        }
    }

    /** 预览状态不继承世界中本地玩家的隐藏标志。 */
    public static PlayerBodyVisibility bodyVisibility(AvatarRenderState state) {
        if (!loaded || PlayerPreviewView.isGuiPreview(state) || RenderBridge.preview || RenderBridge.extraPlayer) {
            return PlayerBodyVisibility.VISIBLE;
        }
        try {
            return PlayerAttachmentRenderBridge.get().adjustBodyVisibility(state, Api.bodyVisibility(state));
        } catch (RuntimeException e) {
            BODY_STATE_WARNING.warn(e);
            return PlayerBodyVisibility.VISIBLE;
        }
    }

    static PlayerBodyVisibility normalizeBodyVisibility(HumanoidArm mainArm, boolean rawLeft, boolean rawRight, boolean hideTorso) {
        // 2.7.3 的 Dynamic Hands 单手分支把主手写到 right、辅手写到 left。
        // 双手（包括地图）和全不隐藏的标志不分惯用手。
        return mainArm == HumanoidArm.LEFT && rawLeft != rawRight
                ? new PlayerBodyVisibility(rawRight, rawLeft, hideTorso)
                : new PlayerBodyVisibility(rawLeft, rawRight, hideTorso);
    }

    /** 模型定位点以像素为单位，偏移以方块为单位。 */
    public static void setViewAnchorHeightPixels(float height) {
        viewAnchorHeight = height / 16.0f;
    }

    // 仅在客户端确认安装后加载，不把对方 API 带进无模组路径或专用服务器。
    private static final class Api {
        private static boolean shouldSuppressHandBackground(float viewPitch) {
            var core = dev.tr7zw.firstperson.FirstPersonModelCore.instance;
            if (core == null || !core.isEnabled()) return false;
            var logic = core.getLogicHandler();
            if (!logic.showVanillaHands()) return true;
            // NeoForge 的 RenderHandEvent 只检查 showVanillaHands；Fabric 还有逐手动态条件。
            if (!"Fabric".equals(PlatformAPI.getPlatformName())) return false;
            var player = net.minecraft.client.Minecraft.getInstance().player;
            return player != null && ((core.getConfig().vanillaHandsSkipSwimming && logic.isSwimming(player))
                    || (logic.dynamicHandsEnabled() && viewPitch > 35.0f));
        }

        private static void registerOffsetHandler() {
            FirstPersonAPI.registerPlayerHandler((PlayerOffsetHandler) (player, tick, original, offset) -> {
                if (GeneralConfig.DISABLE_SELF_MODEL.get()
                        || PlayerCapability.get(player).filter(PlayerCapability::isModelActive).isEmpty()) {
                    return offset;
                }
                // 沿用旧联动：只按模型视角定位点调整纵向位置，保留对方的水平偏移。
                return adjustViewOffset(offset, viewAnchorHeight);
            });
        }

        private static boolean isRenderingPlayer() {
            return FirstPersonAPI.isRenderingPlayer();
        }

        private static boolean isCameraEntity(AvatarRenderState state) {
            return state instanceof LivingEntityRenderStateAccess access && access.isCameraEntity();
        }

        private static PlayerBodyVisibility bodyVisibility(AvatarRenderState state) {
            if (!(state instanceof LivingEntityRenderStateAccess access) || !access.isCameraEntity()) return PlayerBodyVisibility.VISIBLE;
            return normalizeBodyVisibility(state.mainArm, access.hideLeftArm(), access.hideRightArm(), access.hideBody());
        }
    }

    static Vec3 adjustViewOffset(Vec3 offset, float anchorHeight) {
        return new Vec3(offset.x, offset.y + (1.5f - anchorHeight), offset.z);
    }
}
