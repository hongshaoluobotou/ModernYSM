package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapability;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.elfmcys.yesstevemodel.client.renderer.GeoBufferSource;
import com.elfmcys.yesstevemodel.client.renderer.MaidRenderBridge;
import com.elfmcys.yesstevemodel.client.renderer.RendererManager;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.state.EntityMaidRenderState;
import com.github.tartaricacid.touhoulittlemaid.client.renderer.entity.state.ModelType;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;

/**
 * 26.3 submit 体系下 TLM 女仆的 YSM 渲染接管钩子（Fabric 侧）。
 *
 * <p>本类持有全部 TLM 类型引用，作为 common 与 TLM 之间的隔离层：common 侧的
 * {@link MaidRenderBridge} 只暴露一个无 TLM 依赖的函数式接口，{@link #install()} 把
 * 本类的 {@link #render} 注册进去后，mixin 就能在
 * {@code EntityRenderDispatcher.submit} 调用链上问「这是不是需要接管的女仆」。</p>
 *
 * <p>26.3 的差异：1.20.1 的 {@code render(..., MultiBufferSource, ...)} 入口已改为
 * {@code submit(..., SubmitNodeCollector, ...)} 体系，几何写入不再是即时的，而是先用
 * {@link GeoBufferSource} 记录，再在 {@link GeoBufferSource#flush} 时经
 * {@code submitCustomGeometry} 延迟提交。女仆替换渲染器 {@link MaidEntityRenderer} 不注册进任何 EntityRenderers，
 * 由这里直接调用它的 {@code renderEntity}。</p>
 */
public final class MaidRenderHook {

    private static MaidEntityRenderer renderer;

    private MaidRenderHook() {
    }

    /** 由 Fabric 客户端 TLM 联动初始化流程调用，把本钩子装进 common 的桥。 */
    public static void install() {
        MaidRenderBridge.install(MaidRenderHook::render);
        // 资源重载后 EntityRendererProvider.Context（EntityModels / BlockModelResolver 等）会失效，
        // 与 RendererManager.resetRenderers 保持一致：丢弃缓存的渲染器，下次渲染重建。
        net.minecraft.server.packs.resources.ResourceManagerReloadListener listener = resourceManager -> renderer = null;
        rip.ysm.api.client.ClientResourceEvents.registerReloadListener(
                net.minecraft.resources.Identifier.fromNamespaceAndPath("yes_steve_model", "touhou_maid_renderer"), listener);
    }

    /**
     * 返回 true = YSM 已提交该女仆的自定义模型几何。
     *
     * <p>注意：mixin 侧即便拿到 true 也<b>不</b>会把 handled 置为 true，
     * 仍会继续调用原版 {@code original.call(...)}：TLM 的 {@code EntityMaidRenderer#submit}
     * 需要先提交聊天气泡（名牌），再按 {@code ModelType.YSM} 提前 return，
     * 从而避免与原版模型叠画且保留气泡。</p>
     */
    private static boolean render(Entity entity, EntityRenderState state, float partialTick,
                                  PoseStack poseStack, SubmitNodeCollector collector, int packedLight) {
        // 只接管 TLM 女仆，且必须是已切成 YSM 模型的那只（26.3：模型类型在 render state 上，实体侧另有一份同步标记）。
        if (!(entity instanceof EntityMaid maid) || !maid.isYsmModel()) {
            return false;
        }
        if (!(state instanceof EntityMaidRenderState maidState) || maidState.modelType != ModelType.YSM) {
            return false;
        }
        // 26.3：capability 存的是 YSM 的 LivingAnimatable 模型装配体；未就绪时什么都不画，交还 TLM。
        MaidCapability cap = MaidCapabilityClientStore.get(maid).orElse(null);
        if (cap == null) {
            return false;
        }
        // 与 TLM 旧实现一致：每帧把女仆同步过来的模型/贴图写进 capability
        // （GeoEntity#setModelId 内部按 assembly 判等，未变化时开销很小）。
        cap.setYsmModel(maid.getYsmModelId(), maid.getYsmModelTexture());
        cap.updateRoamingVars(maid.roamingVars);
        if (cap.getModelAssembly() == null) {
            return false;
        }
        // 26.3：submit 体系下不能直接拿 VertexConsumer，先用 GeoBufferSource 记录几何，
        // renderEntity 完成后统一 flush 到 SubmitNodeCollector。
        GeoBufferSource bufferSource = new GeoBufferSource();
        MaidEntityRenderer entityRenderer = getRenderer();
        // GeoReplacedEntityRenderer#renderLayers 给 layer 传的是 this.currentCollector（nullable），
        // 而该字段只在 vanilla submit() 入口里设置。本钩子直接调 renderEntity 绕过了 submit，
        // 若不显式设值，手持物品层（MaidHeldItemLayer）拿到 null collector 会 NPE。
        entityRenderer.setCurrentCollector(collector);
        entityRenderer.renderEntity(cap, maid.getYRot(), partialTick, poseStack, bufferSource, packedLight);
        bufferSource.flush(collector, poseStack);
        return true;
    }

    /**
     * 延迟构造替换渲染器：需要 {@link EntityRendererProvider.Context}（26.3 构造参数已扩充），
     * 复用 common 侧 RendererManager 抽出的工厂，避免两处重复维护 context 构造逻辑。
     */
    private static MaidEntityRenderer getRenderer() {
        if (renderer == null) {
            renderer = new MaidEntityRenderer(RendererManager.createContext(Minecraft.getInstance().getResourceManager()));
        }
        return renderer;
    }
}
