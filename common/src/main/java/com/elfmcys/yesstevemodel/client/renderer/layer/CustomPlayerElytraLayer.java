package com.elfmcys.yesstevemodel.client.renderer.layer;

import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import rip.ysm.compat.cosmeticarmorreworked.CosmeticArmorHelper;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.client.renderer.YsmRenderTypes;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoLayerRenderer;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.util.RenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import com.mojang.math.Axis;

// 26.3 port: ElytraModel 移至 net.minecraft.client.model.object.equipment 且绑定 HumanoidRenderState；
// 渲染通过 GeoBufferSource.getBuffer(RenderTypes.armorCutoutNoCull(...)) + renderToBuffer。
public class CustomPlayerElytraLayer extends GeoLayerRenderer<CustomPlayerEntity> {

    // 26.3 port: 鞘翅纹理已迁入装备资源系统（assets/minecraft/equipment/elytra.json → WINGS 层），
    // 旧 textures/entity/elytra.png 已删除，回落路径改为 equipment/wings/elytra.png（vanilla 26.3 实证）
    private static final Identifier WINGS_LOCATION = Identifier.parse("textures/entity/equipment/wings/elytra.png");

    private final ElytraModel elytraModel;

    public CustomPlayerElytraLayer(EntityRendererProvider.Context context) {
        this.elytraModel = new ElytraModel(context.bakeLayer(ModelLayers.ELYTRA));
    }

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, GeoBufferSource bufferSource, int packedLightIn, CustomPlayerEntity entityLivingBaseIn, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, AvatarRenderState renderState) {
        Identifier cloakTextureLocation;
        LivingEntity entity = entityLivingBaseIn.getEntity();
        ItemStack stack = CosmeticArmorHelper.getElytraItem(entity);
        AnimatedGeoModel animatedGeoModel = entityLivingBaseIn.getCurrentModel();
        if (!stack.isEmpty() && animatedGeoModel != null && !animatedGeoModel.elytraBones().isEmpty() && (entity instanceof AbstractClientPlayer abstractClientPlayer)) {
            // 26.3 port: AbstractClientPlayer 皮肤改为 PlayerSkin record（getSkin()），
            // isElytraLoaded/getElytraTextureLocation/isCapeLoaded/getCloakTextureLocation 已删除；
            // 皮肤由 PlayerSkinRenderCache 异步加载，此处直接取 texturePath。
            PlayerSkin skin = abstractClientPlayer.getSkin();
            if (skin.elytra() != null) {
                cloakTextureLocation = skin.elytra().texturePath();
            } else if (skin.cape() != null && abstractClientPlayer.isModelPartShown(PlayerModelPart.CAPE)) {
                cloakTextureLocation = skin.cape().texturePath();
            } else {
                cloakTextureLocation = WINGS_LOCATION;
            }
            poseStack.pushPose();
            renderElytra(poseStack, animatedGeoModel);
            // 26.3 port（2026.12.06 大小/位置修正）：vanilla 模型帧→实体帧换算 = scale(-1,-1,1)·translate(0,-1.501,0)
            // （LivingEntityRenderer.submit 字节码实证），语义是"模型脚线(y=1.5)对齐实体原点"。但
            // prepMatrixForLocator 的锚点是 ElytraLocator 的 pivot = 模型颈部（全部内置模型实测：steve
            // (0,23,2)、酒狐 (0,31,3)，均在 Head pivot 旁），而鞘翅模型的翅膀正是从模型帧 y=0（颈线）
            // 向下垂 20px——故颈部锚点只需 Y 翻转（Rz180 ≡ scale(-1,-1,1)，X 翻转被左右对称翅膀抵消），
            // 翅膀即沿背部垂下 1.25 格（原版比例）。原 translate(0,1.5,0)+scale(2) 是"脚线对齐"换算再叠
            // 2 倍缩放——在颈部锚点上会把翅膀抬到锚点上方 1.5 格并放大一倍（= 2.5 格大板子盖头，
            // 实测截图与历史"1.4×原版像素大板子"= 2×heightScale 吻合）。
            poseStack.rotate(Axis.ZP.rotationDegrees(180.0f));
            // 26.3 port: ElytraModel.setupAnim 签名从 (LivingEntity, ...) 改为 (HumanoidRenderState)，
            // 翅膀旋转（旧实体字段 elytraRotX/Y/Z）与下蹲偏移改从渲染状态读取（isCrouching/
            // elytraRotX/Y/Z）；这些字段由 GeoReplacedEntityRenderer#extractLayerRenderState 经
            // HumanoidMobRenderer.extractHumanoidRenderState 填充（= vanilla AvatarRenderer 提取链）。
            this.elytraModel.setupAnim(renderState);
            // 26.3 port: overlay 必须用 OverlayTexture.NO_OVERLAY（=pack(0, WHITE_OVERLAY_V=10)）——
            // 26.3 重做了 overlay 纹理行布局（RED_OVERLAY_V=3、WHITE_OVERLAY_V=10），字面量 0
            // （=pack(0,0)）采到 v=0 行而非白行，整块模型会被染成受伤红。
            this.elytraModel.renderToBuffer(poseStack, bufferSource.getBuffer(YsmRenderTypes.armorCutoutNoCull(cloakTextureLocation)), packedLightIn, OverlayTexture.NO_OVERLAY, -1);
            poseStack.popPose();
        }
    }

    public void renderElytra(PoseStack poseStack, AnimatedGeoModel model) {
        RenderUtils.prepMatrixForLocator(poseStack, model.elytraBones());
    }
}
