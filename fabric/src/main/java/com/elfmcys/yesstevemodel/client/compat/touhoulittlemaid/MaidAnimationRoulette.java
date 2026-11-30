package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.elfmcys.yesstevemodel.client.gui.AnimationRouletteScreen;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class MaidAnimationRoulette {

    public static boolean canOpenRoulette() {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            return false;
        }
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (!(hitResult instanceof EntityHitResult)) {
            return false;
        }
        Entity entity = ((EntityHitResult) hitResult).getEntity();
        if (entity instanceof EntityMaid entityMaid) {
            if (!entityMaid.isYsmModel()) {
                return false;
            }
            // 26.3：EntityMaid#getOwnerUUID() 已被 TamableAnimal#getOwnerReference() 取代。
            var ownerReference = entityMaid.getOwnerReference();
            return ownerReference != null && localPlayer.getUUID().equals(ownerReference.getUUID());
        }
        return false;
    }

    public static void openRouletteScreen() {
        HitResult hitResult = Minecraft.getInstance().hitResult;
        if (!(hitResult instanceof EntityHitResult)) {
            return;
        }
        Entity entity = ((EntityHitResult) hitResult).getEntity();
        if (!(entity instanceof EntityMaid)) {
            return;
        }
        // 26.3 capability：MaidCapabilityClientStore 取代 1.20.1 的 MaidCapabilityProvider.MAID_CAP。
        MaidCapabilityClientStore.get((EntityMaid) entity).ifPresent(cap -> {
            ModelAssembly modelAssembly = cap.getModelAssembly();
            if (modelAssembly != null && !modelAssembly.getModelData().getModelProperties().getExtraAnimation().isEmpty()) {
                // 26.3：Minecraft#setScreen 改为 setScreenAndShow，直接读屏改为 gui.screen()。
                if (Minecraft.getInstance().gui.screen() == null) {
                    Minecraft.getInstance().setScreenAndShow(new AnimationRouletteScreen(cap.getModelId(), modelAssembly, cap));
                } else if (Minecraft.getInstance().gui.screen() instanceof AnimationRouletteScreen) {
                    Minecraft.getInstance().setScreenAndShow(null);
                }
            }
        });
    }
}
