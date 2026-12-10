package com.elfmcys.yesstevemodel.fabric.mixin.client;

import com.elfmcys.yesstevemodel.client.renderer.PlayerPreviewView;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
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
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fabric 实体肖像预览接管。26.3 使用 {@code InventoryScreen}，26.4 使用 {@code EntityPortraitWidget}。
 *
 * <p>原版直接调用 renderer 创建状态，会绕过 dispatcher 中的实体与渲染状态关联。
 * 通过 dispatcher 提取状态，使 YSM 能接管 PiP 绘制。</p>
 *
 * <p>鼠标跟随旋转保存在渲染状态中，而 YSM geo 渲染读取实体字段。
 * 方法返回时按状态登记 {@link PlayerPreviewView}，供 YSM 提交绘制时应用并还原实体旋转。
 * NeoForge 的对应注入位于 {@code renderEntityInInventoryFollowsAngle}。</p>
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
    private static void ysm$capturePortraitRotation(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1, float scale, float offsetY, float rotationScale, EntityRenderState state, CallbackInfo ci) {
    //#else
    @Inject(method = "extractEntityInInventoryFollowsMouse", at = @At("RETURN"))
    private static void ysm$capturePortraitRotation(GuiGraphicsExtractor guiGraphics, int x0, int y0, int x1, int y1, int scale, float offsetY, float mouseX, float mouseY, LivingEntity entity, CallbackInfo ci, @Local(ordinal = 0) EntityRenderState state) {
    //#endif
        if (state instanceof LivingEntityRenderState living) {
            PlayerPreviewView.registerPortrait(living);
        }
    }
}
