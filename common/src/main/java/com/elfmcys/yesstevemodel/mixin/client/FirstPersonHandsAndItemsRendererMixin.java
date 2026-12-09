package com.elfmcys.yesstevemodel.mixin.client;

import com.elfmcys.yesstevemodel.client.event.ReplacePlayerHandRenderEvent;
import com.elfmcys.yesstevemodel.client.event.RenderFirstPlayerBackground;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.client.renderer.ModelPreviewRenderer;
import com.elfmcys.yesstevemodel.client.renderer.PlayerAttachmentRenderBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import rip.ysm.compat.firstperson.FirstPersonCompat;
import rip.ysm.compat.gun.tacz.TacCompat;

/**
 * 26.3 port: 1.20.1 的第一人称手臂接管点（fabric {@code PlayerRendererHandMixin}，HEAD 注入
 * {@code PlayerRenderer#renderRightHand/renderLeftHand}）在 26.3 已不存在——第一人称手部渲染
 * 整体迁入 {@link FirstPersonHandsAndItemsRenderer}（extract/submit 体系）：
 * <ul>
 *   <li>{@code WorldRendererMixin} 在 {@code LevelRenderer#render} 的 HEAD 注入中等待异步求值，
 *       并在 {@code finally} 中清除动画更新标志。手部在世界渲染返回后提交，
 *       因此本 Mixin 在自定义手臂求值期间临时设置该标志。</li>
 *   <li>手持物品的手臂：{@code submitArmWithItem} → {@code renderPlayerHand} →
 *       {@code AvatarRenderer#renderRightHand/renderLeftHand}（旧 mixin 的目标方法，
 *       26.3 签名变为 (PoseStack, SubmitNodeCollector, int, Identifier, boolean)，无实体参数），
 *       对应 {@link ReplacePlayerHandRenderEvent}（模型自带 ysm 左右手模型，
 *       {@code hasCustomLeftHand/RightHand}）；</li>
 *   <li>空手/背景肢体：{@code renderPlayerArm}（原版直接画 HumanoidModel 手臂），
 *       通常保留原版手臂。{@link RenderFirstPlayerBackground} 在模型有自定义肢体时提交背景模型，
 *       盖住原版手臂。Carry On 接管手部时会取消逐手提交。</li>
 * </ul>
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public class FirstPersonHandsAndItemsRendererMixin {

    /**
     * 对应 1.20.1 fabric {@code PlayerRendererHandMixin}：手持物品手臂（原版皮肤手）接管为
     * YSM 左/右手模型。返回 true = 已渲染自定义模型，取消 vanilla {@code renderPlayerHand}。
     */
    @Unique
    private static boolean ysm$renderArm(HumanoidArm arm, PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        boolean prev = ModelPreviewRenderer.isFirstPerson();
        ModelPreviewRenderer.setFirstPersonMode(true);
        boolean replaced;
        try {
            GeoBufferSource bufferSource = new GeoBufferSource();
            replaced = ReplacePlayerHandRenderEvent.onRenderArm(player, arm, poseStack, bufferSource, packedLight);
            if (replaced) {
                bufferSource.flush(collector, poseStack);
            }
        } finally {
            ModelPreviewRenderer.setFirstPersonMode(prev);
        }
        return replaced;
    }

    //#if MC>=260400
    @Inject(method = "submitPlayerHand", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "renderPlayerHand", at = @At("HEAD"), cancellable = true)
    //#endif
    private void ysm$onRenderHand(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight, HumanoidArm arm, PlayerRenderState playerRenderState, CallbackInfo ci) {
        if (ysm$renderArm(arm, poseStack, submitNodeCollector, packedLight)) {
            ci.cancel();
        }
    }

    /**
     * 对应 1.20.1 forge {@code RenderFirstPlayerForgeHook#onRenderHand}（RenderHandEvent →
     * RenderFirstPlayerBackground）：每帧一次提交带自定义肢体模型的 background（遮盖原版手臂）。
     * resetFrame 移到这里：26.3 中 {@code submitHandsWithItems} 与旧 RenderHandEvent 一样
     * 每帧仅此一次入口。
     */
    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void ysm$onSubmitHandsWithItems(float partialTick, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                            PlayerRenderState playerRenderState, FirstPersonHandsAndItemsRenderState handsState,
                                            CallbackInfo ci) {
        AvatarRenderState avatarState = playerRenderState != null ? playerRenderState.avatarRenderState : null;
        // 1.20.1 RenderHandEvent 的 packedLight；26.3 首人称手臂光坐标来自 avatarRenderState.lightCoords。
        int packedLight = avatarState != null ? avatarState.lightCoords : 0xF000F0;
        RenderFirstPlayerBackground.resetFrame();
        if (avatarState != null && handsState.handRenderSelection != null
                && !PlayerAttachmentRenderBridge.get().shouldSuppressFirstPersonHands()
                && !(FirstPersonCompat.isLoaded() && TacCompat.shouldUseTaczRenderer())
                && !FirstPersonCompat.shouldSuppressHandBackground(avatarState.xRot)) {
            RenderFirstPlayerBackground.onRenderHand(poseStack, submitNodeCollector, packedLight, partialTick);
        }
    }

    // 先于 First-person Model 的同位注入执行，避免对方已补交空手后才取消原版方法。
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true, order = 900)
    private void ysm$suppressCarryingHands(CallbackInfo ci) {
        if (PlayerAttachmentRenderBridge.get().shouldSuppressFirstPersonHands()) ci.cancel();
    }

    @Inject(method = "submitHandsWithItems", at = @At("RETURN"))
    private void ysm$submitFirstPersonAttachment(float partialTick, PoseStack pose, SubmitNodeCollector collector,
                                               PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState handsState,
                                               CallbackInfo ci) {
        if (playerState.avatarRenderState != null && handsState.handRenderSelection != null) {
            PlayerAttachmentRenderBridge.get().submitFirstPerson(pose, collector, playerState.avatarRenderState.lightCoords);
        }
    }
}
