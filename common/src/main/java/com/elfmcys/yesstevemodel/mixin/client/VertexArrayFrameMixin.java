package com.elfmcys.yesstevemodel.mixin.client;

import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class VertexArrayFrameMixin {
    // 四目标 javap 核对：世界、第一人称和 GUI 的 feature 回放都包含在 render() 中。
    @WrapOperation(method = "renderFrame", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;render()V"))
    private void ysm$vertexFrame(GameRenderer renderer, Operation<Void> original) {
        GeoBufferSource.withFrameScratch(() -> original.call(renderer));
    }

    @Inject(method = "clearClientLevel", at = @At("HEAD"))
    private void ysm$clearVertexCache(CallbackInfo ci) {
        GeoBufferSource.clearScratch();
    }

    @Inject(method = "renderFrame", at = @At("HEAD"))
    private void ysm$trimVertexCache(CallbackInfo ci) {
        GeoBufferSource.trimIdleScratch();
    }
}
