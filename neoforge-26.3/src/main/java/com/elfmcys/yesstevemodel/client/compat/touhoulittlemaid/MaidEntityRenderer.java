package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.capability.VehicleCapability;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapability;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability.MaidCapabilityClientStore;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoReplacedEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.GeoLayerRenderer;
import com.github.tartaricacid.touhoulittlemaid.geckolib3.geo.IGeoEntityRenderer;
import com.github.tartaricacid.touhoulittlemaid.init.InitEntities;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Set;

/**
 * 26.3 port：女仆的 YSM 替换渲染器。
 *
 * <p>本渲染器不注册进任何 EntityRenderers；世界内渲染由主代理的 mixin 在
 * EntityRenderDispatcher.submit 处直接调用 {@link #renderEntity}（26.3 的
 * render 入口已改为 submit 体系，见 GeoReplacedEntityRenderer）。</p>
 */
public class MaidEntityRenderer extends GeoReplacedEntityRenderer<EntityMaid, MaidCapability> implements IGeoEntityRenderer<EntityMaid> {

    // 26.3：原 EntityType.MINECART / EntityType.BOAT 已迁到 EntityTypes（且 BOAT 细化为 OAK_BOAT）。
    private static final Set<EntityType<?>> CUSTOM_RIDERS = Set.<EntityType<?>>of(EntityTypes.MINECART, EntityTypes.OAK_BOAT, InitEntities.BROOM.get());

    /**
     * 26.3：TLM 的 GeoLayerRenderer 泛型已改为 &lt;S extends EntityRenderState, D extends GeckoRenderData&gt;，
     * 第二参不再是渲染器类型，因此这里用通配符列表承接（原 1.20.1 为 GeoLayerRenderer&lt;EntityMaid, MaidEntityRenderer&gt;）。
     */
    public final List<GeoLayerRenderer<?, ?>> maidLayerRenderer;

    public MaidEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.maidLayerRenderer = new ObjectArrayList<>();
        // 1.20.1 由 TLM 把 GeckoLayerMaidHeld 等 gecko layer copy 进来；26.3 的 layer 接口
        // 已分成 render-state 制（TLM）与 AnimatableEntity 制（YSM），照搬 copy 不再可行。
        // 这里补回等价的手持物品层，复刻 GeckoLayerMaidHeld 的"挂手部骨骼 + 手持偏移"语义。
        // 注意必须加到基类的 layerRenderers（renderLayers 遍历它），而非仅接口字段 maidLayerRenderer。
        this.addLayerRenderer(new MaidHeldItemLayer(context));
    }

    public MaidCapability getMaidCapability(EntityMaid maid) {
        return MaidCapabilityClientStore.get(maid).orElseGet(() -> new MaidCapability(maid, true));
    }

    @Override
    public MaidCapability getGeoEntity(EntityMaid maid) {
        return getMaidCapability(maid);
    }

    @Override
    public void addGeoLayerRenderer(GeoLayerRenderer<?, ?> geoLayerRenderer) {
        this.maidLayerRenderer.add(geoLayerRenderer);
    }

    @Override
    public void geoRender(EntityMaid maid, float entityYaw, float partialTick, PoseStack poseStack,
                          SubmitNodeCollector submitNodeCollector, CameraRenderState camera) {
        // 26.3 适配：IGeoEntityRenderer.geoRender 只给 SubmitNodeCollector，
        // 而 renderEntity(...) 需要 GeoBufferSource + packedLight，并依赖 submit 期的
        // setCurrentCollector / setCurrentRTB / extractLayerRenderState 一整套状态。
        // 此处不硬造渲染管线：女仆的 YSM 渲染由主代理的 mixin 在
        // EntityRenderDispatcher.submit 处直接调用 renderEntity(...)，避免重复渲染。
        // 保留 ifPresent 仅作「该女仆存在 YSM capability」的语义锚点。
        MaidCapabilityClientStore.get(maid).ifPresent(cap -> {
            // no-op：实际渲染见类注释与 mixin 入口
        });
    }

    @Override
    public void setupRotations(EntityMaid maid, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        super.setupRotations(maid, poseStack, ageInTicks, rotationYaw, partialTicks);
        if (maid.isMaidInSittingPose()) {
            poseStack.translate(0.0d, -0.5d, 0.0d);
            return;
        }

        Entity entity = maid.getVehicle();
        if (entity instanceof Player) {
            poseStack.translate(-0.05d, 0.19d, 0.24d);
        } else if (entity != null && CUSTOM_RIDERS.contains(entity.getType()) && VehicleCapability.get(entity).isEmpty()) {
            // 26.3：原 entity.getCapability(VehicleCapabilityProvider.VEHICLE_CAP).isPresent() 改为静态查询。
            poseStack.translate(0.0d, -0.5d, 0.0d);
        }
    }

    /**
     * 26.3：LivingEntityRenderer#getTextureLocation 已改为基于 render state 的
     * {@code getTextureLocation(AvatarRenderState)}，EntityMaid 重载已不存在。
     * 基类默认就返回 MissingTexture，这里显式覆写以表明真实贴图由 renderEntity 内部处理。
     */
    @Override
    @NotNull
    public Identifier getTextureLocation(AvatarRenderState state) {
        return MissingTextureAtlasSprite.getLocation();
    }
}
