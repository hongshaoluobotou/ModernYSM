package com.elfmcys.yesstevemodel.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import rip.ysm.compat.carryon.CarryOnCompat;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererCarryOnMixin {
    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getRenderType(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;ZZZ)Lnet/minecraft/client/renderer/rendertype/RenderType;"),
            require = 1)
    private RenderType ysm$skipReplacedPlayerModel(LivingEntityRenderer<?, ?, ?> renderer, LivingEntityRenderState state,
                                                  boolean bodyVisible, boolean translucent, boolean glowing, Operation<RenderType> original) {
        return CarryOnCompat.isCarrierFallbackPass(state) ? null : original.call(renderer, state, bodyVisible, translucent, glowing);
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/layers/RenderLayer;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/client/renderer/entity/state/EntityRenderState;FF)V"),
            require = 1)
    private void ysm$submitCarryOnLayer(RenderLayer<?, ?> layer, PoseStack pose, SubmitNodeCollector collector,
                                     int light, EntityRenderState state, float yRot, float xRot, Operation<Void> original) {
        if (state instanceof AvatarRenderState avatar && CarryOnCompat.submitCarryLayer(layer, avatar, pose, collector, light)) return;
        if (!CarryOnCompat.isCarrierFallbackPass(state)) {
            original.call(layer, pose, collector, light, state, yRot, xRot);
        }
    }
}
