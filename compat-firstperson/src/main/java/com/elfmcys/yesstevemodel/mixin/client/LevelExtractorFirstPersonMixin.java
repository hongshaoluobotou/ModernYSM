package com.elfmcys.yesstevemodel.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import rip.ysm.compat.firstperson.FirstPersonTacCompat;

@Mixin(LevelExtractor.class)
public class LevelExtractorFirstPersonMixin {
    @WrapMethod(method = "extractVisibleEntities")
    private void extractVisibleEntities(Camera camera, Frustum frustum, DeltaTracker delta, LevelRenderState state,
                                        Operation<Void> original) {
        FirstPersonTacCompat.extract(camera, () -> original.call(camera, frustum, delta, state));
    }
}
