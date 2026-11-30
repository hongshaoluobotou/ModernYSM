package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.animation.molang.TLMBinding;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.elfmcys.yesstevemodel.client.entity.LivingAnimatable;
import com.elfmcys.yesstevemodel.client.model.ModelResourceBundle;
import com.elfmcys.yesstevemodel.client.model.PlayerModelBundle;
import com.elfmcys.yesstevemodel.geckolib3.core.enums.PlayState;
import com.elfmcys.yesstevemodel.geckolib3.core.event.predicate.AnimationEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoReplacedEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.platform.Platform;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/**
 * TLM 联动门面（26.3 / Fabric）。
 *
 * <p>1.20.1 用 Forge ModList + VersionRange + FMLEnvironment 判定；26.3 经 TLM 自身的
 * 平台抽象 {@link Platform#get()} 判定（Fabric 实现由 TLM jar 的 META-INF/services 提供）。
 * 渲染器不在此注册：主代理的 mixin 直接调用 {@code MaidEntityRenderer#renderEntity}。</p>
 */
public final class TouhouLittleMaidCompat {

    private static final String MOD_ID = "touhou_little_maid";
    private static Boolean isLoaded;

    private TouhouLittleMaidCompat() {
    }

    public static boolean isLoaded() {
        if (isLoaded == null) {
            // 软依赖：用 YSM 自己的平台抽象判定，TLM 未安装时零类加载触达 TLM 的 Platform
            //（其静态初始化依赖 ServiceLoader，缺实现会直接抛异常）。
            isLoaded = rip.ysm.api.PlatformAPI.isModLoaded(MOD_ID);
        }
        return isLoaded;
    }

    public static void init() {
        if (isLoaded()) {
            // 1.20.1 的 MaidEventHandler.init() 注册屏幕/客户端 tick 事件，registerMaidRenderer 注册渲染器。
            // 26.3：渲染器由 mixin 接管（直接调用 MaidEntityRenderer#renderEntity），故只装渲染桥。
            MaidEventHandler.init();
            MaidAnimation.registerAnimationStates();
            MaidRenderHook.install();
            // 26.3 用 UUID 键的静态表替代 Forge capability，需自行在实体卸载时回收。
            MaidCapabilityClientStore.registerEvents();
        }
    }

    @Nullable
    public static Object buildControllers(PlayerModelBundle modelBundle, ModelResourceBundle resourceBundle) {
        if (isLoaded()) {
            return MaidAnimationController.buildControllers(modelBundle, resourceBundle);
        }
        return null;
    }

    public static boolean isMaidEntity(Entity entity) {
        return isLoaded() && MaidEventHandler.isMaid(entity);
    }

    public static boolean isMaidRideable(Entity entity) {
        return isLoaded() && MaidEventHandler.isYsmModelMaid(entity);
    }

    public static boolean isSimplePlanesEntity(Entity entity) {
        return isLoaded() && MaidEventHandler.isChair(entity);
    }

    public static boolean isImmersiveAircraftEntity(Entity entity) {
        return isLoaded() && MaidEventHandler.isSit(entity);
    }

    public static boolean isMaidItem(Item item) {
        return isLoaded() && MaidEventHandler.isGohei(item);
    }

    public static String getMaidEntityId(Entity entity) {
        return isLoaded() ? MaidEventHandler.getChairModelId(entity) : StringPool.EMPTY;
    }

    public static boolean isMaidSitting(LivingEntity livingEntity) {
        return isLoaded() && MaidEventHandler.isMaidFishing(livingEntity);
    }

    public static void registerMaidAnimStates(TLMBinding tlmBinding) {
        if (isLoaded()) {
            MaidBinding.registerBindings(tlmBinding);
        } else {
            registerDummyBindings(tlmBinding);
        }
    }

    private static void registerDummyBindings(TLMBinding binding) {
        binding.livingEntityVar("is_begging", ctx -> false);
        binding.livingEntityVar("is_sitting", ctx -> false);
        binding.livingEntityVar("has_backpack", ctx -> false);
        binding.livingEntityVar("favorability_point", ctx -> 0);
        binding.livingEntityVar("favorability_level", ctx -> 0);
        binding.livingEntityVar("task_id", ctx -> StringPool.EMPTY);
        binding.livingEntityVar("schedule", ctx -> StringPool.EMPTY);
        binding.livingEntityVar("activity", ctx -> StringPool.EMPTY);
        binding.livingEntityVar("gomoku_win_count", ctx -> 0);
        binding.livingEntityVar("gomoku_rank", ctx -> 1);
        binding.livingEntityVar("game_statue", ctx -> StringPool.EMPTY);
        binding.livingEntityVar("backpack_type", ctx -> StringPool.EMPTY);
        binding.livingEntityVar("is_entity", ctx -> true);
        binding.livingEntityVar("is_statue", ctx -> false);
        binding.livingEntityVar("is_garage_kit", ctx -> false);
        binding.livingEntityVar("show_item", ctx -> StringPool.EMPTY);
    }

    @Nullable
    public static PlayState handleMaidInteraction(AnimationEvent<LivingAnimatable<?>> event, LivingEntity livingEntity, Entity entity) {
        if (isLoaded()) {
            return MaidInteractionAnimHandler.handleMaidInteractionAnim(event, livingEntity, entity);
        }
        return null;
    }

    public static boolean isMaidChatAvailable() {
        return isLoaded() && MaidAnimationRoulette.canOpenRoulette();
    }

    public static void openMaidChat() {
        if (isLoaded()) {
            MaidAnimationRoulette.openRouletteScreen();
        }
    }

    /**
     * 26.3 未使用旧版的「女仆预览渲染器」路径，直接返回 null。
     */
    @Nullable
    public static GeoReplacedEntityRenderer<?, ?> getMaidPreviewRenderer(LivingAnimatable<?> animatable) {
        return null;
    }
}
