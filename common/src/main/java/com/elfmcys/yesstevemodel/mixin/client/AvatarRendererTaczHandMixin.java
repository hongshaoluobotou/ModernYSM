package com.elfmcys.yesstevemodel.mixin.client;

import com.elfmcys.yesstevemodel.client.event.ReplacePlayerHandRenderEvent;
import com.elfmcys.yesstevemodel.client.compat.tacz.TaczAccess;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.client.renderer.ModelPreviewRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** TACZ 按枪包手部定位骨骼直接调用 AvatarRenderer，绕过 vanilla 的 renderPlayerHand。 */
@Mixin(AvatarRenderer.class)
public class AvatarRendererTaczHandMixin {
    @Unique
    private static boolean ysm$replaceTaczArm(HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light) {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        TaczAccess access = TaczAccess.get();
        // 切槽后真实主手已变，但 TACZ 仍会用暂存旧枪提交收枪动画的手臂。
        if (access == null || !access.isRenderingMainHandGun(player.getMainHandItem())) return false;
        boolean firstPerson = ModelPreviewRenderer.isFirstPerson();
        ModelPreviewRenderer.setFirstPersonMode(true);
        try {
            GeoBufferSource buffer = new GeoBufferSource();
            // 保留调用方的枪包骨骼矩阵：换弹/检视/瞄准仍由 TACZ 驱动，仅替换手臂几何。
            boolean replaced = ReplacePlayerHandRenderEvent.onRenderArm(player, arm, pose, buffer, light);
            if (replaced) buffer.flush(collector, pose);
            return replaced;
        } finally {
            ModelPreviewRenderer.setFirstPersonMode(firstPerson);
        }
    }

    //#if MC>=260400
    @Inject(method = "submitRightHand", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "renderRightHand", at = @At("HEAD"), cancellable = true)
    //#endif
    private void ysm$rightTaczArm(PoseStack pose, SubmitNodeCollector collector, int light, Identifier texture, boolean sleeve, CallbackInfo ci) {
        if (ysm$replaceTaczArm(HumanoidArm.RIGHT, pose, collector, light)) ci.cancel();
    }

    //#if MC>=260400
    @Inject(method = "submitLeftHand", at = @At("HEAD"), cancellable = true)
    //#else
    @Inject(method = "renderLeftHand", at = @At("HEAD"), cancellable = true)
    //#endif
    private void ysm$leftTaczArm(PoseStack pose, SubmitNodeCollector collector, int light, Identifier texture, boolean sleeve, CallbackInfo ci) {
        if (ysm$replaceTaczArm(HumanoidArm.LEFT, pose, collector, light)) ci.cancel();
    }
}
