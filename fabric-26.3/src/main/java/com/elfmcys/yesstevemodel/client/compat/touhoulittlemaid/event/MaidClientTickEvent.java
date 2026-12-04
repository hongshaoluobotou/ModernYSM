package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.event;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.event.YsmMaidClientTickEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import rip.ysm.api.env.EnvType;
import rip.ysm.api.env.Environment;

@Environment(EnvType.CLIENT)
public class MaidClientTickEvent {

    public void onMaidClientTick(YsmMaidClientTickEvent event) {
        LocalPlayer localPlayer = Minecraft.getInstance().player;
        if (localPlayer == null) {
            return;
        }
        EntityMaid maid = event.getMaid();
        // 26.3 已无 getOwnerUUID()：owner 以 EntityReference 存储，等价比较其 UUID。
        var ownerReference = maid.getOwnerReference();
        if (ownerReference != null && localPlayer.getUUID().equals(ownerReference.getUUID())) {
            tickMaidModel(maid);
        }
    }

    private void tickMaidModel(EntityMaid entityMaid) {
        MaidCapabilityClientStore.get(entityMaid).ifPresent(cap -> {
        });
    }
}
