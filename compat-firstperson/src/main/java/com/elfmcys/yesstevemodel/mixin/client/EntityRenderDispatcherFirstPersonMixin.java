package com.elfmcys.yesstevemodel.mixin.client;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import rip.ysm.compat.firstperson.FirstPersonTacCompat;

@Mixin(EntityRenderDispatcher.class)
public class EntityRenderDispatcherFirstPersonMixin {
    @Inject(method = "extractEntity", at = @At("RETURN"))
    private void extractEntityPost(Entity entity, float partialTick, CallbackInfoReturnable<EntityRenderState> cir) {
        if (cir.getReturnValue() instanceof AvatarRenderState avatar) {
            FirstPersonTacCompat.hideConflictingArms(entity, avatar);
        }
    }
}
