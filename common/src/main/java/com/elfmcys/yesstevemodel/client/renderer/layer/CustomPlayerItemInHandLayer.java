package com.elfmcys.yesstevemodel.client.renderer.layer;

import rip.ysm.compat.slashblade.SlashBladeRenderer;
import rip.ysm.compat.slashblade.SlashBladeCompat;
import rip.ysm.compat.gun.swarfare.SWarfareCompat;
import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoLayerRenderer;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import rip.ysm.compat.gun.tacz.TacCompat;
import com.elfmcys.yesstevemodel.geckolib3.util.RenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import com.mojang.math.Axis;

// 26.3 port: 手持物品挂接到手部骨骼；
// ItemInHandRenderer.renderItem(...) 已移除，改用 ItemModelResolver + ItemStackRenderState.submit(...)。
public class CustomPlayerItemInHandLayer extends GeoLayerRenderer<CustomPlayerEntity> {

    private final ItemModelResolver itemModelResolver;

    public CustomPlayerItemInHandLayer(EntityRendererProvider.Context context) {
        this.itemModelResolver = context.getItemModelResolver();
    }

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, GeoBufferSource bufferSource, int packedLightIn, CustomPlayerEntity entityLivingBaseIn, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, AvatarRenderState renderState) {
        LivingEntity entity = entityLivingBaseIn.getEntity();
        AnimatedGeoModel animatedGeoModel = entityLivingBaseIn.getCurrentModel();
        if (animatedGeoModel == null) {
            return;
        }
        ItemStack offhandItem = entity.getOffhandItem();
        ItemStack mainHandItem = entity.getMainHandItem();
        if (!offhandItem.isEmpty() || !mainHandItem.isEmpty()) {
            poseStack.pushPose();
            boolean useExtraPlayer = entityLivingBaseIn.isRenderLayersFirst();
            if (!animatedGeoModel.rightHandBones().isEmpty()) {
                if (SlashBladeCompat.isSlashBladeItem(mainHandItem)) {
                    SlashBladeRenderer.renderOnEntity(entity, animatedGeoModel, poseStack, bufferSource, packedLightIn, mainHandItem, partialTick);
                } else {
                    TacCompat.handleGunSound(entity, mainHandItem);
                    renderItem(animatedGeoModel, entity, mainHandItem, ItemDisplayContext.THIRD_PERSON_RIGHT_HAND, HumanoidArm.RIGHT, poseStack, submitNodeCollector, packedLightIn);
                    TacCompat.handleItemSound(mainHandItem);
                }
            }
            if (!animatedGeoModel.leftHandBones().isEmpty()) {
                if (SlashBladeCompat.isSlashBladeItem(offhandItem)) {
                    SlashBladeRenderer.renderRightWaist(animatedGeoModel, poseStack, bufferSource, packedLightIn, offhandItem);
                } else {
                    if (!SWarfareCompat.isGunItem(offhandItem) && !hasTaczHolster(offhandItem, animatedGeoModel)) {
                        renderItem(animatedGeoModel, entity, offhandItem, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, HumanoidArm.LEFT, poseStack, submitNodeCollector, packedLightIn);
                    }
                }
            }
            poseStack.popPose();
            renderTaczHolster(offhandItem, animatedGeoModel, entity, poseStack, submitNodeCollector, packedLightIn);
            SWarfareCompat.applyGunTransform(offhandItem, animatedGeoModel, entity, poseStack, packedLightIn, partialTick);
        }
    }

    private boolean hasTaczHolster(ItemStack stack, AnimatedGeoModel model) {
        var access = com.elfmcys.yesstevemodel.client.compat.tacz.TaczAccess.get();
        if (access == null || !access.isGun(stack)) return false;
        return !(access.gunType(stack).equals("pistol") ? model.tacPistolBones() : model.tacRifleBones()).isEmpty();
    }

    private void renderTaczHolster(ItemStack stack, AnimatedGeoModel model, LivingEntity entity,
                                  PoseStack pose, SubmitNodeCollector collector, int light) {
        if (!hasTaczHolster(stack, model)) return;
        var access = com.elfmcys.yesstevemodel.client.compat.tacz.TaczAccess.get();
        boolean pistol = access.gunType(stack).equals("pistol");
        pose.pushPose();
        try {
            if (RenderUtils.prepMatrixForLocator(pose, pistol ? model.tacPistolBones() : model.tacRifleBones())) return;
            if (pistol) pose.translate(0, -0.125, 0);
            pose.scale(0.65f, 0.65f, 0.65f);
            pose.rotate(Axis.YP.rotationDegrees(pistol ? -90 : -180));
            if (pistol) pose.rotate(Axis.ZP.rotationDegrees(90));
            submitItem(entity, stack, ItemDisplayContext.FIXED, pose, collector, light);
        } finally {
            pose.popPose();
        }
    }

    public void renderItem(AnimatedGeoModel model, LivingEntity livingEntity, ItemStack itemStack, ItemDisplayContext itemDisplayContext, HumanoidArm humanoidArm, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int i) {
        if (!itemStack.isEmpty()) {
            boolean isLeftHand = humanoidArm == HumanoidArm.LEFT;
            poseStack.pushPose();
            if (!applyItemBoneTransform(humanoidArm, poseStack, model)) {
                poseStack.translate(0.0d, -0.0625d, -0.1d);
                poseStack.rotate(Axis.XP.rotationDegrees(-90.0f));
                if (SWarfareCompat.isGunItem(itemStack)) {
                    poseStack.translate(0.1d, 0.0d, 0.0d);
                    poseStack.scale(1.25f, 1.25f, 1.25f);
                }
                submitItem(livingEntity, itemStack, itemDisplayContext, poseStack, submitNodeCollector, i);
            }
            poseStack.popPose();
            (isLeftHand ? model.rightHandChain() : model.leftHandChains()).forEach(list -> {
                poseStack.pushPose();
                if (!RenderUtils.prepMatrixForLocator(poseStack, list)) {
                    poseStack.translate(0.0d, -0.0625d, -0.1d);
                    poseStack.rotate(Axis.XP.rotationDegrees(-90.0f));
                    if (SWarfareCompat.isGunItem(itemStack)) {
                        poseStack.scale(1.25f, 1.25f, 1.25f);
                    }
                    submitItem(livingEntity, itemStack, itemDisplayContext, poseStack, submitNodeCollector, i);
                }
                poseStack.popPose();
            });
        }
    }

    public boolean applyItemBoneTransform(HumanoidArm humanoidArm, PoseStack poseStack, AnimatedGeoModel model) {
        if (humanoidArm == HumanoidArm.LEFT) {
            return RenderUtils.prepMatrixForLocator(poseStack, model.leftHandBones());
        }
        return RenderUtils.prepMatrixForLocator(poseStack, model.rightHandBones());
    }

    private void submitItem(LivingEntity livingEntity, ItemStack itemStack, ItemDisplayContext itemDisplayContext, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight) {
        ItemStackRenderState itemRenderState = new ItemStackRenderState();
        this.itemModelResolver.updateForLiving(itemRenderState, itemStack, itemDisplayContext, livingEntity);
        if (!itemRenderState.isEmpty()) {
            if (TacCompat.isGun(itemStack)) {
                // SpecialModelRenderer 在 submit 内同步读取上下文，再把几何放入延迟队列。
                try (var ignored = new com.elfmcys.yesstevemodel.client.compat.tacz.TaczRenderScope(
                        livingEntity == net.minecraft.client.Minecraft.getInstance().player,
                        itemStack == livingEntity.getMainHandItem())) {
                    itemRenderState.submit(poseStack, submitNodeCollector, packedLight, OverlayTexture.NO_OVERLAY, 0);
                }
            } else {
                itemRenderState.submit(poseStack, submitNodeCollector, packedLight, OverlayTexture.NO_OVERLAY, 0);
            }
        }
    }
}
