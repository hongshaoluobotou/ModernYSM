package com.elfmcys.yesstevemodel.neoforge.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.tr7zw.firstperson.LogicHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import rip.ysm.compat.gun.tacz.TacCompat;

@Pseudo
@Mixin(targets = "dev.tr7zw.firstperson.forge.RenderHandEventListener", remap = false)
public class RenderHandEventListenerMixin {
    @WrapOperation(method = "onRender", at = @At(value = "INVOKE",
            target = "Ldev/tr7zw/firstperson/LogicHandler;showVanillaHands()Z"))
    private boolean showVanillaHands(LogicHandler handler, Operation<Boolean> original) {
        // NeoForge 先派发手部事件，再调用 TaCZ 包装的逐手提交。只阻止 FPM 自己取消，不撤销其他监听器对事件的取消。
        return TacCompat.shouldUseTaczRenderer() || original.call(handler);
    }
}
