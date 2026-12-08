package rip.ysm.compat.gun.tacz;

import com.elfmcys.yesstevemodel.client.animation.molang.CtrlBinding;
import com.elfmcys.yesstevemodel.client.entity.LivingAnimatable;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.ILoopType;
import com.elfmcys.yesstevemodel.geckolib3.core.event.predicate.AnimationEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.enums.PlayState;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;

/** 26.3 TACZ 通用实现：三条移植线、所有已有加载器共用；无 TACZ 硬依赖。 */
public final class TacCompat {
    private static final java.util.Map<LivingAnimatable<?>, ActionSample> ACTIONS =
            new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private record ActionSample(Identifier gun, String prefix, double remaining) {
    }
    private TacCompat() {
    }

    public static boolean isLoaded() {
        return TacAccess.get() != null;
    }

    public static boolean isGun(ItemStack stack) {
        return isLoaded() && TacAccess.get().isGun(stack);
    }

    public static boolean shouldUseTaczRenderer() {
        return TacAccess.shouldUseTaczRenderer();
    }

    public static boolean shouldReplacePlayerHand(LocalPlayer player) {
        return TacAccess.shouldReplacePlayerHand(player);
    }

    public static String getGunType(ItemStack stack) {
        return isLoaded() ? TacAccess.get().gunType(stack) : "";
    }

    private static TacAccess.State state(LivingEntity entity) {
        return isLoaded() ? TacAccess.get().state(entity) : new TacAccess.State(0, 0, 0, 0, 0);
    }

    public static void registerControllerFunctions(CtrlBinding binding) {
        // 即使未安装 TACZ 也注册同名同型绑定，避免模型表达式解析期塌缩成常量 0。
        binding.livingEntityVar("tac_hold_gun", ctx -> isGun(ctx.entity().getMainHandItem()));
        binding.livingEntityVar("tac_gun_type", ctx -> getGunType(ctx.entity().getMainHandItem()));
        binding.livingEntityVar("tac_gun_id", ctx -> {
            Identifier id = getGunTexture(ctx.entity().getMainHandItem());
            return id == null ? "" : id.toString();
        });
        binding.livingEntityVar("tac_is_fire", ctx -> state(ctx.entity()).shoot() > 0);
        binding.livingEntityVar("tac_is_aim", ctx -> state(ctx.entity()).aim() > 0);
        binding.livingEntityVar("tac_is_reload", ctx -> state(ctx.entity()).reload() > 0);
        binding.livingEntityVar("tac_is_melee", ctx -> state(ctx.entity()).melee() > 0);
        binding.livingEntityVar("tac_is_draw", ctx -> state(ctx.entity()).draw() > 0);
        binding.livingEntityVar("tac_fire_mode", ctx -> isLoaded() ? TacAccess.get().fireMode(ctx.entity().getMainHandItem()) : "");
    }

    public static PlayState handleTaczAnimState(LivingEntity entity, AnimationEvent<? extends LivingAnimatable<?>> event, String animation, ILoopType loopType) {
        if (!isGun(entity.getMainHandItem())) return null;
        return play(event, event.getAnimatable().getAnimation("tac:" + animation) != null ? "tac:" + animation : animation, loopType);
    }

    public static PlayState handleGunHoldAnimState(ItemStack stack, AnimationEvent<? extends LivingAnimatable<?>> event) {
        if (!isGun(stack)) return null;
        LivingEntity entity = event.getAnimatable().getEntity();
        boolean crawling = !entity.isSwimming() && entity.getPose() == Pose.SWIMMING;
        String prefix = crawling ? (Math.abs(event.getLimbSwingAmount()) > 0.05 ? "tac:climb:" : "tac:climbing:")
                : state(entity).aim() > 0 ? "tac:aim:"
                : entity.onGround() && entity.isSprinting() ? "tac:run:" : "tac:hold:";
        return playGun(event, stack, prefix, ILoopType.EDefaultLoopTypes.LOOP);
    }

    public static PlayState handleGunActionAnimState(ItemStack stack, AnimationEvent<? extends LivingAnimatable<?>> event) {
        if (!isGun(stack)) return null;
        LivingEntity entity = event.getAnimatable().getEntity();
        TacAccess.State state = state(entity);
        String prefix;
        if (state.reload() > 0) prefix = "tac:reload:";
        else if (state.melee() > 0) prefix = "tac:melee:";
        else if (state.shoot() > 0) {
            boolean crawling = !entity.isSwimming() && entity.getPose() == Pose.SWIMMING && Math.abs(event.getLimbSwingAmount()) <= 0.05;
            prefix = crawling ? "tac:climbing:fire:" : state.aim() > 0 ? "tac:aim:fire:" : "tac:hold:fire:";
        } else {
            ACTIONS.remove(event.getAnimatable());
            return PlayState.CONTINUE;
        }
        double remaining = state.reload() > 0 ? state.reload() : state.melee() > 0 ? state.melee() : state.shoot();
        ActionSample sample = new ActionSample(getGunTexture(stack), prefix, remaining);
        ActionSample previous = ACTIONS.put(event.getAnimatable(), sample);
        // 各移植线的事件总线不同；以实际同步冷却的新周期重置动作，避免第二次同名动作不重播。
        if (previous == null || !java.util.Objects.equals(previous.gun(), sample.gun())
                || !previous.prefix().equals(prefix) || remaining > previous.remaining()) {
            play(event, "empty", ILoopType.EDefaultLoopTypes.LOOP);
        }
        return playGun(event, stack, prefix, ILoopType.EDefaultLoopTypes.PLAY_ONCE);
    }

    private static PlayState playGun(AnimationEvent<? extends LivingAnimatable<?>> event, ItemStack stack, String prefix, ILoopType loop) {
        ConditionTAC conditions = event.getAnimatable().getModelConfig().getTAC();
        String custom = conditions == null ? "" : conditions.doTest(stack, prefix);
        if (!custom.isBlank()) return play(event, custom, loop);
        String type = getGunType(stack);
        return play(event, prefix + (type.equals("pistol") ? "pistol" : type.equals("rpg") ? "rpg" : "rifle"), loop);
    }

    private static PlayState play(AnimationEvent<?> event, String name, ILoopType loop) {
        event.getController().setAnimation(name, loop);
        return PlayState.CONTINUE;
    }

    public static Identifier getGunTexture(ItemStack stack) {
        return isLoaded() ? TacAccess.get().gunId(stack) : null;
    }

    // 旧签名保留给现有调用方；26.3 挂枪改由持物层带 collector 提交，不再即时渲染。
    public static void applyItemTransform(ItemStack stack, AnimatedGeoModel model, LivingEntity entity, PoseStack poseStack, int light, float partialTick) {
    }

    // 提交期上下文已由持物层的 TacRenderScope 成对设置/恢复，保留旧签名兼容其它调用方。
    public static void handleGunSound(LivingEntity entity, ItemStack stack) {
    }

    public static void handleItemSound(ItemStack stack) {
    }
}
