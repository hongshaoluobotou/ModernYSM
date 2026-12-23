package rip.ysm.api.impl;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
//#if MC>=260400
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
//#else
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
//#endif
import rip.ysm.api.client.HudRenderer;

import java.util.ArrayList;
import java.util.List;

/**
 * NeoForge 侧的 HUD 元素注册。
 *
 * <p>与 fabric 版（{@code HudElementRegistry.addLast}）语义一致：追加到最上层。
 * 事件是 mod 总线事件，故先入队，由客户端入口点调用 {@link #init(IEventBus)} 后统一注册。
 */
public final class HudImpl {

    private record Pending(Identifier id, HudRenderer renderer) {
    }

    private static final List<Pending> PENDING = new ArrayList<>();
    private static boolean hooked;

    private HudImpl() {
    }

    public static void init(IEventBus modBus) {
        if (hooked) {
            return;
        }
        hooked = true;
        //#if MC>=260400
        modBus.addListener(RegisterHudLayersEvent.class, event -> {
        //#else
        modBus.addListener(RegisterGuiLayersEvent.class, event -> {
        //#endif
            for (Pending pending : PENDING) {
                //#if MC>=260400
                event.registerAboveAll(pending.id(), guiGraphics ->
                        pending.renderer().extractRenderState(guiGraphics, guiGraphics.deltaTracker()));
                //#else
                event.registerAboveAll(pending.id(), pending.renderer()::extractRenderState);
                //#endif
            }
            PENDING.clear();
        });
    }

    public static void registerHudElement(Identifier id, HudRenderer renderer) {
        PENDING.add(new Pending(id, renderer));
    }
}
