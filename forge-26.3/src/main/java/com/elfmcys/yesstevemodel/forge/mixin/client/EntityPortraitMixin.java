package com.elfmcys.yesstevemodel.forge.mixin.client;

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
import net.minecraft.world.entity.LivingEntity;
//#endif
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Forge 实体肖像预览接管。26.3 使用 {@code InventoryScreen}，26.4 使用 {@code EntityPortraitWidget}。
 *
 * <p>{@code @WrapOperation} 把调用
 * {@code renderer.createRenderState(entity, 1.0f)} 换成
 * {@code dispatcher.extractEntity(entity, partialTick)}，以填充 state→entity 弱键表、
 * 让 YSM 接管在 PiP 预览里生效；RETURN 处按渲染状态对象弱键登记鼠标跟随旋转。</p>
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

    //#if MC>=260400
    @Inject(method = "extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFFLnet/minecraft/client/renderer/entity/state/EntityRenderState;)V", at = @At("RETURN"))
    private static void ysm$capturePortraitRotation(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                                            float scale, float offsetY, float rotationScale, EntityRenderState state, CallbackInfo ci) {
    //#else
    @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("RETURN"))
    private static void ysm$capturePortraitRotation(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1,
                                                            int scale, float offsetY, float mouseX, float mouseY, LivingEntity entity,
                                                            CallbackInfo ci, @Local(ordinal = 0) EntityRenderState state) {
    //#endif
        if (state instanceof LivingEntityRenderState living) {
            PlayerPreviewView.registerPortrait(living);
        }
    }
}
