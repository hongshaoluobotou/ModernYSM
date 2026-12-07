package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.YesSteveModel;
import com.elfmcys.yesstevemodel.mixin.client.EquipmentAssetsAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import rip.ysm.api.PlatformAPI;
import rip.ysm.api.client.ClientResourceEvents;
import rip.ysm.compat.sbackpack.SBackpackCompat;

public class RendererManager {

    private static CustomPlayerRenderer playerRenderer;

    private static ProjectileRenderer projectileRenderer;

    private static HandItemRenderer handRenderer;

    private static VehicleRenderer vehicleRenderer;

    private RendererManager() {
    }

    public static void register() {
        if (PlatformAPI.isServer()) {
            return;
        }
        ResourceManagerReloadListener listener = resourceManager -> resetRenderers();
        ClientResourceEvents.registerReloadListener(Identifier.fromNamespaceAndPath(YesSteveModel.MOD_ID, "renderer_manager"), listener);
    }

    private static void resetRenderers() {
        Minecraft.getInstance().execute(GeoBufferSource::clearScratch);
        playerRenderer = null;
        projectileRenderer = null;
        handRenderer = null;
        vehicleRenderer = null;
    }

    /**
     * 26.3 port: EntityRendererProvider.Context 构造参数已扩充（MapRenderer/EquipmentAssetManager/
     * AtlasManager/PlayerSkinRenderCache/PalettedTextureManager 等），按 Minecraft 单例逐个补齐。
     *
     * <p>抽成 public 是为了让加载器侧的 TLM 女仆渲染器（fabric/.../MaidRenderHook）也能构造
     * 同款 context：26.3 的女仆替换渲染器不再注册进 EntityRenderers，而是由 mixin 在
     * EntityRenderDispatcher.submit 处直接调用 renderEntity，需要自行准备 context。
     * 行为与原 initRenderers 内联版本完全一致。</p>
     */
    public static EntityRendererProvider.Context createContext(ResourceManager resourceManager) {
        EntityRenderDispatcher entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        return new EntityRendererProvider.Context(
                entityRenderDispatcher,
                new net.minecraft.client.renderer.block.BlockModelResolver(Minecraft.getInstance().getModelManager()),
                Minecraft.getInstance().getItemModelResolver(),
                Minecraft.getInstance().getMapRenderer(),
                resourceManager,
                Minecraft.getInstance().getEntityModels(),
                // 鞘翅走原版装备资源层，必须共享已完成资源重载的资产管理器。
                ((EquipmentAssetsAccessor) entityRenderDispatcher).ysm$getEquipmentAssets(),
                Minecraft.getInstance().getAtlasManager(),
                Minecraft.getInstance().font,
                Minecraft.getInstance().playerSkinRenderCache(),
                Minecraft.getInstance().getPalettedTextureManager());
    }

    private static void initRenderers(ResourceManager resourceManager) {
        if (!YesSteveModel.isAvailable()) {
            return;
        }
        EntityRendererProvider.Context context = createContext(resourceManager);
        playerRenderer = new CustomPlayerRenderer(context);
        projectileRenderer = new ProjectileRenderer(context);
        handRenderer = new HandItemRenderer();
        vehicleRenderer = new VehicleRenderer(context);
        SBackpackCompat.setupRenderLayers();
    }

    public static CustomPlayerRenderer getPlayerRenderer() {
        if (playerRenderer == null) {
            initRenderers(Minecraft.getInstance().getResourceManager());
        }
        return playerRenderer;
    }

    public static ProjectileRenderer getProjectileRenderer() {
        if (projectileRenderer == null) {
            initRenderers(Minecraft.getInstance().getResourceManager());
        }
        return projectileRenderer;
    }

    public static HandItemRenderer getHandRenderer() {
        if (handRenderer == null) {
            initRenderers(Minecraft.getInstance().getResourceManager());
        }
        return handRenderer;
    }

    public static VehicleRenderer getVehicleRenderer() {
        if (vehicleRenderer == null) {
            initRenderers(Minecraft.getInstance().getResourceManager());
        }
        return vehicleRenderer;
    }
}
