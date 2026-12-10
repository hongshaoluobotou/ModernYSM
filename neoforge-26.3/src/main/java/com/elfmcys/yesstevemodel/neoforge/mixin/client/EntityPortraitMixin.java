package com.elfmcys.yesstevemodel.neoforge.mixin.client;

import com.elfmcys.yesstevemodel.client.renderer.PlayerPreviewView;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
//#if MC<260400
import com.llamalad7.mixinextras.sugar.Local;
//#endif
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#if MC>=260400
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
//#else
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
//#endif
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
//#if MC<260400
import net.minecraft.world.entity.LivingEntity;
//#endif
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * NeoForge 实体肖像预览接管。26.3 使用 {@code InventoryScreen}，26.4 使用 {@code EntityPortraitWidget}。
 *
 * <p>NeoForge 的鼠标跟随预览委托给 {@code renderEntityInInventoryFollowsAngle}。
 * 在该方法结束时记录已提取的旋转，也覆盖直接传入角度的调用。</p>
 *
 * <p>通过 dispatcher 提取预览状态，将实体与渲染状态关联，使 YSM 能接管 PiP 绘制。</p>
 */
//#if MC>=260400
@Mixin(EntityPortraitWidget.class)
//#else
@Mixin(InventoryScreen.class)
//#endif
public class EntityPortraitMixin {

    //#if MC>=260400
    private static final String EXTRACT_RENDER_STATE = "extractRenderState(Lnet/minecraft/world/entity/Entity;)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;";
    //#else
    private static final String EXTRACT_RENDER_STATE = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;";
    //#endif

    @WrapOperation(method = EXTRACT_RENDER_STATE,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/EntityRenderer;createRenderState(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;"))
    private static EntityRenderState ysm$extractViaDispatcher(EntityRenderer<?, ?> renderer, Entity entity, float partialTick, Operation<EntityRenderState> original) {
        return Minecraft.getInstance().getEntityRenderDispatcher().extractEntity(entity, partialTick);
    }

    @Inject(method = "renderEntityInInventoryFollowsAngle", at = @At("RETURN"))
    //#if MC>=260400
    private static void ysm$capturePortraitRotation(GuiGraphicsExtractor guiGraphics, int x0, int y0,
                                                           int x1, int y1, float scale, float offsetY,
                                                           float angleX, float angleY, EntityRenderState state,
                                                           CallbackInfo ci) {
    //#else
    private static void ysm$capturePortraitRotation(GuiGraphicsExtractor guiGraphics, int x0, int y0,
                                                            int x1, int y1, int scale, float angleX, float angleY,
                                                            float unused, LivingEntity entity, CallbackInfo ci,
                                                            @Local(ordinal = 0) EntityRenderState state) {
    //#endif
        if (state instanceof LivingEntityRenderState living) {
            PlayerPreviewView.registerPortrait(living);
        }
    }
}
