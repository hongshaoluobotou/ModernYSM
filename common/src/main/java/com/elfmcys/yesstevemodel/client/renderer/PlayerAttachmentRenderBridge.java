package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** 可选联动的玩家附件入口。只由客户端入口安装；未安装时不改变渲染。 */
public interface PlayerAttachmentRenderBridge {
    static PlayerAttachmentRenderBridge get() {
        return Holder.renderer;
    }

    static void install(PlayerAttachmentRenderBridge renderer) {
        Holder.renderer = renderer;
    }

    /** 在动画求值后调整本次提交的骨骼并提交附件；若保留了骨骼调整，返回绘制后必须执行的还原操作。 */
    default @Nullable Runnable submitAttachmentAndApplyPose(Player player, AnimatedGeoModel model, PoseStack pose,
                                                            SubmitNodeCollector collector, AvatarRenderState state,
                                                            int light, float partialTick, boolean visible) {
        return null;
    }

    /**
     * 自定义玩家已提交时，视需要借用原版提交补画附件。
     * 返回 true 表示已调用 vanillaSubmit，并保留了原版的名牌和缰绳提交，
     * 调用方必须跳过自己的名牌和缰绳补交，避免重复绘制。
     * 返回 false 时不得调用 vanillaSubmit，调用方仍负责补交名牌和缰绳。
     * 借用原版提交的实现必须屏蔽已由 YSM 提交的模型和其他重复几何。
     */
    default boolean trySubmitFallback(Player player, AvatarRenderState state, Runnable vanillaSubmit) {
        return false;
    }

    /** 独立于逐手回调，每帧至多提交一次本地第一人称附件。 */
    default void submitFirstPerson(PoseStack pose, SubmitNodeCollector collector, int light) {
    }

    /** 世界身体和随后提交的第一人称手部共享一帧的附件去重状态。 */
    default void beginFrame() {
    }

    default boolean shouldSuppressFirstPersonHands() {
        return false;
    }

    default PlayerBodyVisibility adjustBodyVisibility(AvatarRenderState state, PlayerBodyVisibility visibility) {
        return visibility;
    }

    /** 是否存在不计入玩家网格包围盒的附件。 */
    default boolean hasAttachmentExcludedFromModelBounds(Player player) {
        return false;
    }

    final class Holder {
        private static PlayerAttachmentRenderBridge renderer = new PlayerAttachmentRenderBridge() {};

        private Holder() {}
    }
}
