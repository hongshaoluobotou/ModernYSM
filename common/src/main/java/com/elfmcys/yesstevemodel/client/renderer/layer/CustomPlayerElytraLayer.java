package com.elfmcys.yesstevemodel.client.renderer.layer;

import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.client.event.PlayerSkinTextureManager;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import com.elfmcys.yesstevemodel.config.GeneralConfig.VanillaElytraMode;
import com.elfmcys.yesstevemodel.geckolib3.core.processor.IBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoLayerRenderer;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.util.RenderUtils;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.object.equipment.ElytraModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public class CustomPlayerElytraLayer extends GeoLayerRenderer<CustomPlayerEntity> {
    private final ElytraModel elytraModel;
    private final ElytraModel babyModel;
    private final EquipmentLayerRenderer equipmentRenderer;

    public CustomPlayerElytraLayer(EntityRendererProvider.Context context) {
        elytraModel = new ElytraModel(context.bakeLayer(ModelLayers.ELYTRA));
        babyModel = new ElytraModel(context.bakeLayer(ModelLayers.ELYTRA_BABY));
        equipmentRenderer = context.getEquipmentRenderer();
    }

    @Override
    public void render(PoseStack poseStack, SubmitNodeCollector submitNodeCollector, GeoBufferSource bufferSource, int packedLightIn, CustomPlayerEntity entityLivingBaseIn, float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks, float netHeadYaw, float headPitch, AvatarRenderState renderState) {
        VanillaElytraMode mode = GeneralConfig.SHOW_VANILLA_ELYTRA.get();
        if (renderState == null || submitNodeCollector == null || !allowsModel(mode, entityLivingBaseIn.getModelId())) return;
        AnimatedGeoModel model = entityLivingBaseIn.getCurrentModel();
        if (model == null) return;
        // 官方 26.1.2：胸甲 EQUIPPABLE.assetId + 有效定位矩阵，再交由 WINGS 装备资源层决定是否绘制。
        ItemStack stack = renderState.chestEquipment;
        var equipment = stack.get(DataComponents.EQUIPPABLE);
        if (equipment == null || equipment.assetId().isEmpty()) return;

        poseStack.pushPose();
        try {
            if (!applyWingPose(poseStack, model.elytraBones(), mode)) return;
            var skin = renderState.skin;
            Identifier texture = null;
            if (skin != null) {
                if (skin.elytra() != null) texture = skin.elytra().texturePath();
                else if (skin.cape() != null && renderState.showCape) texture = skin.cape().texturePath();
            }
            equipmentRenderer.renderLayers(EquipmentClientInfo.LayerType.WINGS, equipment.assetId().orElseThrow(),
                    renderState.isBaby ? babyModel : elytraModel, renderState, stack, poseStack, submitNodeCollector,
                    renderState.lightCoords, texture, renderState.outlineColor, 0);
        } finally {
            poseStack.popPose();
        }
    }

    static boolean allowsModel(VanillaElytraMode mode, String modelId) {
        return switch (mode) {
            case OFF -> false;
            case ALEX_STEVE -> PlayerSkinTextureManager.isAlexOrSteve(modelId);
            case AUTO, ALL -> true;
        };
    }

    // 自动挡复刻官方 26.1.2 的矩阵门控：空链或祖先三轴全零意味着没有定位矩阵。
    // 末端缩放仍乘入矩阵，末端 pivot 不撤销。这里不猜测模型是否自带翅膀：例如大正酒狐
    // 的酒壶飞行动画在官方实测中仍给出了有效定位矩阵，不能只凭 elytra_fly 动画名隐藏。
    // 因此默认仅显示内置 Alex/Steve：有效定位并不表示原版鞘翅不会与模型自带表现同时出现。
    static boolean applyWingPose(PoseStack poseStack, List<? extends IBone> chain, VanillaElytraMode mode) {
        if (hasLocator(chain, mode == VanillaElytraMode.ALL)) {
            RenderUtils.prepMatrixForLocator(poseStack, chain);
            poseStack.rotateDegrees(Axis.ZP, 180.0f);
        } else if (mode == VanillaElytraMode.ALL) {
            // 没有定位可用时，采用原版 LivingEntityRenderer 的模型坐标变换及 WingsLayer 的背部偏移。
            // 必须从原始姿势开始，不能在已经被零缩放的定位矩阵上继续变换。
            poseStack.scale(-1.0f, -1.0f, 1.0f);
            poseStack.translate(0.0f, -1.501f, 0.125f);
        } else {
            return false;
        }
        return true;
    }

    private static boolean hasLocator(List<? extends IBone> chain, boolean includeTerminal) {
        int limit = includeTerminal ? chain.size() : chain.size() - 1;
        for (int i = 0; i < limit; i++) {
            IBone bone = chain.get(i);
            if (bone.getScaleX() == 0 && bone.getScaleY() == 0 && bone.getScaleZ() == 0) return false;
        }
        return !chain.isEmpty();
    }
}
