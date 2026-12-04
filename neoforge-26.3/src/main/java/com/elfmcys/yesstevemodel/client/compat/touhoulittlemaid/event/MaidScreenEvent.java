package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.event;

import com.elfmcys.yesstevemodel.client.gui.TouhouMaidModelScreen;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.event.OpenYsmMaidScreenEvent;
import net.minecraft.client.Minecraft;
import rip.ysm.api.env.EnvType;
import rip.ysm.api.env.Environment;

@Environment(EnvType.CLIENT)
public final class MaidScreenEvent {

    public void onOpenMaidScreen(OpenYsmMaidScreenEvent event) {
        // 26.3：Minecraft#setScreen 已改为 setScreenAndShow（见 MaidAnimationRoulette 同一适配）。
        Minecraft.getInstance().setScreenAndShow(new TouhouMaidModelScreen(event.getMaid()));
    }
}
