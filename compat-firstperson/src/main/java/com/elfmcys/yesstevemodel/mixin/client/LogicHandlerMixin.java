package com.elfmcys.yesstevemodel.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.tr7zw.firstperson.api.ActivationHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import rip.ysm.compat.firstperson.FirstPersonTacCompat;

@Pseudo
@Mixin(targets = "dev.tr7zw.firstperson.LogicHandler", remap = false)
public class LogicHandlerMixin {
    @WrapOperation(method = "shouldApplyThirdPerson(Z)Z", at = @At(value = "INVOKE",
            target = "Ldev/tr7zw/firstperson/api/ActivationHandler;preventFirstperson()Z"))
    private boolean preventFirstperson(ActivationHandler handler, Operation<Boolean> original) {
        return !FirstPersonTacCompat.permitsBodyDespiteGuard(handler) && original.call(handler);
    }
}
