package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapability;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.geckolib3.core.processor.IBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoLayerRenderer;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.util.RenderUtils;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 女仆 YSM 模型的手持物品层（26.3 port）。
 *
 * <p>1.20.1 的实现是 TLM 的 {@code GeckoLayerMaidHeld} —— TLM 初始化 YSM 渲染器时，
 * 通过 {@code ysmMaidRenderer.addGeoLayerRenderer(layerRenderer.copy(...))} 把 gecko 的 layer
 * 复制进 YSM 渲染器。26.3 迁移时这条复制链丢失（TLM 的 layer 接口已改为 render-state 制，
 * YSM 的 layer 还是 AnimatableEntity 制，无法照搬 copy），导致女仆切到 YSM 模型后手持物品不渲染。</p>
 *
 * <p>本层复刻旧语义：物品从女仆实体直接取，挂到 YSM 模型的手部骨骼上提交。
 * 与 {@code CustomPlayerItemInHandLayer} 的写法一致，26.3 的 {@code ItemInHandRenderer.renderItem}
 * 已移除，改用 {@link ItemModelResolver} + {@link ItemStackRenderState#submit}。</p>
 */
public class MaidHeldItemLayer extends GeoLayerRenderer<MaidCapability> {

    private final ItemModelResolver itemModelResolver;

    public MaidHeldItemLayer(EntityRendererProvider.Context context) {
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, GeoBufferSource bufferSource,
                       int packedLightIn, MaidCapability cap, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch,
                       AvatarRenderState renderState) {
        AnimatedGeoModel model = cap.getCurrentModel();
        if (model == null) {
            return;
        }
        EntityMaid maid = cap.getEntity();
        renderArm(maid, model, HumanoidArm.RIGHT, poseStack, submitNodeCollector, packedLightIn);
        renderArm(maid, model, HumanoidArm.LEFT, poseStack, submitNodeCollector, packedLightIn);
    }

    private void renderArm(EntityMaid maid, AnimatedGeoModel model, HumanoidArm arm, PoseStack poseStack,
                           SubmitNodeCollector submitNodeCollector, int packedLight) {
        ItemStack stack = maid.getItemHeldByArm(arm);
        if (stack.isEmpty()) {
            return;
        }
        List<IBone> bones = arm == HumanoidArm.RIGHT ? model.rightHandBones() : model.leftHandBones();
        if (bones.isEmpty()) {
            return;
        }
        ItemDisplayContext displayContext = arm == HumanoidArm.RIGHT
                ? ItemDisplayContext.THIRD_PERSON_RIGHT_HAND
                : ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
        poseStack.pushPose();
        RenderUtils.prepMatrixForLocator(poseStack, bones);
        // 与 1.20.1 GeckoLayerMaidHeld#renderArmWithItem 一致的手持偏移/朝向。
        poseStack.translate(0.0d, -0.0625d, -0.1d);
        poseStack.rotate(Axis.XP.rotationDegrees(-90.0f));
        ItemStackRenderState itemState = new ItemStackRenderState();
        this.itemModelResolver.updateForLiving(itemState, stack, displayContext, maid);
        if (!itemState.isEmpty()) {
            itemState.submit(poseStack, submitNodeCollector, packedLight, OverlayTexture.NO_OVERLAY, 0);
        }
        poseStack.popPose();
    }
}
