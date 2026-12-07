package com.elfmcys.yesstevemodel.mixin.client;

import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.resources.model.EquipmentAssetManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EntityRenderDispatcher.class)
public interface EquipmentAssetsAccessor {
    @Accessor("equipmentAssets")
    EquipmentAssetManager ysm$getEquipmentAssets();
}
