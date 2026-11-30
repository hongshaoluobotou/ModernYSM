package com.elfmcys.yesstevemodel.client.renderer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.entity.Entity;

/**
 * 26.3 submit 体系下的「女仆渲染桥」。
 *
 * <p>为什么需要这座桥：{@code common} 模块是被 Fabric / Forge / NeoForge 三个加载器共享的，
 * 严禁 import 任何 TLM（{@code com.github.tartaricacid.*}）类；而真正认识 TLM 女仆实体、
 * render state 与 capability 的代码只能放在 {@code fabric}（或对应加载器）模块里。
 * 与此同时，接管点 {@link com.elfmcys.yesstevemodel.mixin.client.EntityRenderDispatcherMixin}
 * 位于 common，需要在 26.3 的 {@code EntityRenderDispatcher.submit} 调用链上问一下
 * 「这是不是一只需要 YSM 接管的 TLM 女仆」。</p>
 *
 * <p>因此用一个无 TLM 依赖的函数式 {@link Handler} 做单向解耦：common 侧的 mixin 只调用
 * {@link #renderIfAvailable}，fabric 侧在 TLM 联动初始化时 {@link #install} 真正的处理器。
 * TLM 未安装 / 未初始化时 {@code handler} 为 null，调用点得到 false，行为与从前完全一致
 * （零类加载触达 TLM，不会发生 NoClassDefFoundError）。</p>
 */
public final class MaidRenderBridge {

    /**
     * 女仆渲染处理器，由加载器侧（如 fabric 的 MaidRenderHook）提供。
     * 返回 true 表示 YSM 已提交该女仆的自定义模型几何；
     * 返回 false 表示这不是需要接管的女仆，调用方应照常走原版提交链。
     */
    public interface Handler {
        boolean render(Entity entity, EntityRenderState state, float partialTick,
                       PoseStack poseStack, SubmitNodeCollector collector, int packedLight);
    }

    private static volatile Handler handler;

    private MaidRenderBridge() {
    }

    public static void install(Handler h) {
        handler = h;
    }

    /**
     * 26.3：渲染入口已由 1.20.1 的 {@code render(LivingEntity,...,MultiBufferSource,...)}
     * 变为基于 {@link EntityRenderState} 的 {@code submit(..., SubmitNodeCollector, ...)}；
     * 因此桥接参数也从 {@code MultiBufferSource} 换成了 {@link SubmitNodeCollector}。
     */
    public static boolean renderIfAvailable(Entity entity, EntityRenderState state, float partialTick,
                                            PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        Handler h = handler;
        return h != null && h.render(entity, state, partialTick, poseStack, collector, packedLight);
    }
}
