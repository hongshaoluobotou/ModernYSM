package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.client.animation.molang.CtrlBinding;
import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.client.renderer.PlayerAttachmentRenderBridge;
import com.elfmcys.yesstevemodel.client.renderer.PlayerBodyVisibility;
import com.elfmcys.yesstevemodel.client.renderer.PlayerPreviewView;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.IAnimationController;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import rip.ysm.api.PlatformAPI;
import rip.ysm.api.event.ClientEvents;
import rip.ysm.compat.firstperson.FirstPersonCompat;
import rip.ysm.compat.gun.tacz.TacCompat;
import tschipp.carryon.client.render.CarryingItemRenderLayer;
import tschipp.carryon.client.render.ICarryOnRenderState;
import tschipp.carryon.common.carry.CarryOnDataManager;

import java.util.Optional;
import java.util.function.BiFunction;

public final class CarryOnCompat {
    private static volatile boolean loaded;
    private record FallbackPass(Player player, AvatarRenderState state) {}
    private static final ThreadLocal<FallbackPass> FALLBACK_PASS = new ThreadLocal<>();
    private static boolean firstPersonBodySubmitted;
    private static boolean previousFirstPersonGrip;

    static void markFirstPersonBodySubmitted() {
        firstPersonBodySubmitted = true;
    }

    static void resetFirstPersonSubmission() {
        previousFirstPersonGrip = firstPersonBodySubmitted;
        firstPersonBodySubmitted = false;
    }

    static boolean wasUsingFirstPersonGrip() {
        return previousFirstPersonGrip;
    }

    static boolean needsFirstPersonFallback() {
        return !firstPersonBodySubmitted;
    }

    private CarryOnCompat() {
    }

    public static void init() {
        if (loaded) return;
        if (PlatformAPI.isModLoaded("carryon")) {
            RenderApi.install();
            loaded = true;
        }
    }

    public static boolean isLoaded() {
        return loaded;
    }

    public static Optional<BiFunction<String, CustomPlayerEntity, IAnimationController<CustomPlayerEntity>>> getControllerFactory() {
        if (!isLoaded()) {
            return Optional.empty();
        }
        return Optional.of((name, player) -> new CarryOnAnimationController(player, name));
    }

    public static boolean isCarriedByPlayer(Player player) {
        return CarryOnDataHelper.isCarriedByPlayer(player);
    }

    private static boolean hasCarriedObject(Player player) {
        var type = CarryOnDataHelper.getCarryType(player);
        return type == CarryOnDataHelper.CarryType.BLOCK || type == CarryOnDataHelper.CarryType.ENTITY;
    }

    private static void submitVanillaAttachmentFallback(Player player, AvatarRenderState state, Runnable vanillaSubmit) {
        FallbackPass previous = FALLBACK_PASS.get();
        FALLBACK_PASS.set(new FallbackPass(player, state));
        try {
            vanillaSubmit.run();
        } finally {
            if (previous == null) FALLBACK_PASS.remove();
            else FALLBACK_PASS.set(previous);
        }
    }

    public static boolean isCarrierFallbackPass(EntityRenderState state) {
        // 被搬运的生物也会进入 LivingEntityRenderer，身份比较只匹配搬运者的状态。
        FallbackPass pass = FALLBACK_PASS.get();
        return pass != null && pass.state() == state;
    }

    /** 返回 true 表示这一层已接管（也包括明确不画的视图）。 */
    public static boolean submitCarryLayer(RenderLayer<?, ?> layer, AvatarRenderState state, PoseStack pose,
                                           SubmitNodeCollector collector, int light) {
        if (!isLoaded() || !RenderApi.isCarryingLayer(layer)) return false;
        FallbackPass pass = FALLBACK_PASS.get();
        if (pass != null && pass.state() == state) {
            CarryOnAttachmentRenderer.submitLayerFallback(pass.player(), pose, collector, light);
            return true;
        }
        return RenderApi.submitCoexistenceLayer(state, pose, collector, light);
    }

    public static void registerBindings(CtrlBinding binding) {
        // 即使未安装 Carry On，也要注册查询，供引用它们的模型包解析。
        binding.livingEntityVar("carryon_type", ctx -> {
            if (!(ctx.entity() instanceof Player player)) {
                return StringPool.EMPTY;
            }
            return switch (CarryOnDataHelper.getCarryType(player)) {
                case ENTITY -> "entity";
                case BLOCK -> "block";
                case PLAYER -> "player";
                case NONE -> StringPool.EMPTY;
            };
        });
        binding.livingEntityVar("carryon_is_princess", ctx -> CarryOnDataHelper.isCarriedByPlayer(ctx.entity()));
    }

    private static final class RenderApi implements PlayerAttachmentRenderBridge {
        // Carry On 2.12.2 共存时禁用自己的绘制入口，包括第一人称手部。
        private static final boolean EXTERNAL_FIRST_PERSON = PlatformAPI.isModLoaded("firstperson")
                || PlatformAPI.isModLoaded("firstpersonmod");

        private static void install() {
            PlayerAttachmentRenderBridge.install(new RenderApi());
            ClientEvents.onTick(CarryOnAttachmentRenderer::tick);
            ClientEvents.onPlayDisconnect(() -> {
                firstPersonBodySubmitted = previousFirstPersonGrip = false;
                CarryOnAttachmentRenderer.clearClientState();
            });
        }

        @Override
        public Runnable submitAttachmentAndApplyPose(Player player, AnimatedGeoModel model, PoseStack pose,
                                                     SubmitNodeCollector collector, AvatarRenderState state,
                                                     int light, float partialTick, boolean visible) {
            return CarryOnHandPlacement.submitAttachmentAndApplyPose(player, model, pose, collector, state, light, partialTick, visible);
        }

        @Override
        public boolean trySubmitFallback(Player player, AvatarRenderState state, Runnable vanillaSubmit) {
            if (CarryOnHandPlacement.consumeSubmission(state) || !hasCarriedObject(player)
                    || (EXTERNAL_FIRST_PERSON && isLocalFirstPersonWorld(player, state))) return false;
            submitVanillaAttachmentFallback(player, state, vanillaSubmit);
            return true;
        }

        @Override
        public void beginFrame() {
            resetFirstPersonSubmission();
        }

        @Override
        public void submitFirstPerson(PoseStack pose, SubmitNodeCollector collector, int light) {
            var player = Minecraft.getInstance().player;
            // 优先跟随可见身体的握点；只有世界身体未提交时才补画相机空间附件。
            if (EXTERNAL_FIRST_PERSON && needsFirstPersonFallback() && player != null && isLocalFirstPersonWorld(player, null)) {
                CarryOnAttachmentRenderer.submitFirstPerson(player, pose, collector, light);
            }
        }

        @Override
        public boolean hasAttachmentExcludedFromModelBounds(Player player) {
            return hasCarriedObject(player);
        }

        @Override
        public boolean shouldSuppressFirstPersonHands() {
            var player = Minecraft.getInstance().player;
            if (!EXTERNAL_FIRST_PERSON || player == null || !isLocalFirstPersonWorld(player, null)) return false;
            try {
                var data = CarryOnDataManager.getCarryData(player);
                // 收枪暂存栈仍由 TACZ 画手；搬运附件继续走原有的身体/相机回退路径。
                if (data.isCarrying() && FirstPersonCompat.isLoaded()
                        && TacCompat.shouldUseTaczRenderer()) return false;
                // 与 Carry On 2.12.2 draw 的返回值一致：脚本按惯用手决定是否取消。
                var script = data.getActiveScript();
                return suppressHands(data.isCarrying(), player.getMainArm(),
                        script.isEmpty() || script.get().scriptRender().renderLeftArm(),
                        script.isEmpty() || script.get().scriptRender().renderRightArm());
            } catch (RuntimeException e) {
                CarryOnRenderErrors.Stage.FIRST_PERSON.warn(e);
                return false;
            }
        }

        @Override
        public PlayerBodyVisibility adjustBodyVisibility(AvatarRenderState state, PlayerBodyVisibility visibility) {
            // 逐手提交被取消时，需要实际身体的双手托举物体，而非隐藏两套手臂。
            var player = Minecraft.getInstance().player;
            if (player != null && hasCarriedObject(player)
                    && FirstPersonCompat.isFirstPersonBodyState(state)
                    && shouldSuppressFirstPersonHands()) {
                return new PlayerBodyVisibility(false, false, visibility.hideTorso());
            }
            return visibility;
        }

        private static boolean isCarryingLayer(RenderLayer<?, ?> layer) {
            return layer instanceof CarryingItemRenderLayer<?>;
        }

        private static boolean submitCoexistenceLayer(AvatarRenderState state, PoseStack pose,
                                                      SubmitNodeCollector collector, int light) {
            // 未接管玩家模型时，两个模组共存仍要补上被上游全局禁用的搬运层。
            if (!EXTERNAL_FIRST_PERSON) return false;
            Player player = state instanceof ICarryOnRenderState carry ? carry.getPlayer() : null;
            if (player != null && hasCarriedObject(player) && !isLocalFirstPersonWorld(player, state)) {
                CarryOnAttachmentRenderer.submitLayerFallback(player, pose, collector, light);
            }
            return true;
        }
    }

    static boolean isLocalFirstPersonWorld(Player player, AvatarRenderState state) {
        var client = Minecraft.getInstance();
        return isLocalFirstPersonWorld(player == client.player && player == client.getCameraEntity(),
                client.options.getCameraType().isFirstPerson(), PlayerPreviewView.isGuiPreview(state));
    }

    static boolean isLocalFirstPersonWorld(boolean localCameraPlayer, boolean firstPerson, boolean preview) {
        return localCameraPlayer && firstPerson && !preview;
    }

    static boolean suppressHands(boolean carrying, HumanoidArm mainArm, boolean scriptLeft, boolean scriptRight) {
        return carrying && (mainArm == HumanoidArm.LEFT ? scriptLeft : scriptRight);
    }
}
