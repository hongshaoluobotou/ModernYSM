package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.client.renderer.MaidRenderBridge;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import tschipp.carryon.Constants;
import tschipp.carryon.client.render.CarryRenderHelper;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;
import tschipp.carryon.utils.SizeHelper;

import java.util.function.Consumer;

/** 准备并提交搬运附件，统一拥有借用的 Carry On 展示缓存。 */
final class CarryOnAttachmentRenderer {
    private static final CarryOnDisplayCache<Player> DISPLAY_CACHE = new CarryOnDisplayCache<>(player -> {
        try {
            CarryRenderHelper.clearRenderEntity(player);
        } catch (RuntimeException e) {
            CarryOnRenderErrors.Stage.CACHE_CLEANUP.warn(e);
        }
    });
    private static final float BLOCK_SCALE = 0.6f;

    private CarryOnAttachmentRenderer() {}

    static void tick() {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            clearClientState();
            return;
        }
        var players = level.players();
        DISPLAY_CACHE.invalidateMatching(player -> player.isRemoved() || player.level() != level || !players.contains(player));
        CarryOnHandPlacement.retainTrackedPlayers(players);
        for (Player player : players) {
            try {
                var data = CarryOnDataManager.getCarryData(player);
                if (data.isCarrying(CarryOnData.CarryType.ENTITY)) {
                    DISPLAY_CACHE.invalidateIfChanged(player, data.getContentNbt());
                } else {
                    DISPLAY_CACHE.invalidate(player);
                }
                CarryOnHandPlacement.tickPlayer(player, data);
            } catch (RuntimeException e) {
                DISPLAY_CACHE.invalidate(player);
                CarryOnHandPlacement.stopTracking(player);
                CarryOnRenderErrors.Stage.TICK.warn(e);
            }
        }
    }

    static void clearClientState() {
        DISPLAY_CACHE.clear();
        CarryOnHandPlacement.clearClientState();
    }

    static PreparedAttachment prepareAttachment(Player player, CarryOnData data, SubmitNodeCollector collector,
                                                        int light, Minecraft mc) {
        if (data.isCarrying(CarryOnData.CarryType.BLOCK)) {
            BlockState block = data.getBlock();
            var item = prepareBlockItem(player, mc);
            if (item.isEmpty()) return null;
            float yaw = Constants.CLIENT_CONFIG.facePlayer != CarryRenderHelper.isChest(block.getBlock()) ? 180 : 0;
            return new PreparedAttachment(block, CarryRenderHelper.getRenderWidth(player) * BLOCK_SCALE,
                    CarryRenderHelper.getRenderHeight(player) * BLOCK_SCALE, BLOCK_SCALE, yaw,
                    CarryOnCameraClearance.itemBounds(item),
                    pose -> item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0));
        }

        Entity carried = getTrackedDisplayEntity(player, data);
        if (carried == null || carried instanceof Player) return null;
        float entityWidth = SizeHelper.getEntityWidth(carried), entityHeight = SizeHelper.getEntityHeight(carried);
        float scale = (10.0f - Math.min(9.9f, entityWidth * entityHeight)) * 0.08f;
        boolean sideways = Constants.CLIENT_CONFIG.rotateEntitiesSideways;
        float yaw = sideways ? 90 : 180;
        // Carry On 的生物宽度修正，直接从已取得的副本算，不再查一次缓存。
        float width = sideways ? entityWidth - entityWidth * entityWidth * 0.35f : entityWidth * 0.9f;
        return new PreparedAttachment(null, width * scale, entityHeight * scale,
                scale, yaw, CarryOnCameraClearance.entityBounds(entityWidth, entityHeight),
                prepareDisplayEntity(carried, collector, light, mc));
    }

    /** 沿用 Carry On 的层矩阵和脚本变换，但不经过会静默捕获异常的 draw。 */
    static void submitLayerFallback(Player player, PoseStack pose, SubmitNodeCollector collector, int light) {
        submitWithCarryOnTransform(player, pose, collector, light, false);
    }

    static void submitFirstPerson(Player player, PoseStack pose, SubmitNodeCollector collector, int light) {
        submitWithCarryOnTransform(player, pose, collector, light, true);
    }

    private static void submitWithCarryOnTransform(Player player, PoseStack source, SubmitNodeCollector collector,
                                                   int light, boolean firstPerson) {
        try {
            var data = CarryOnDataManager.getCarryData(player);
            var mc = Minecraft.getInstance();
            var pose = new PoseStack();
            pose.last().set(source.last());
            if (data.isCarrying(CarryOnData.CarryType.BLOCK)) {
                var item = prepareBlockItem(player, mc);
                if (!item.isEmpty()) {
                    // Carry On 的第三人称 helper 会弹出输入栈的一层，再返回独立的栈。
                    if (!firstPerson) pose.pushPose();
                    PoseStack transformed = CarryRenderHelper.setupBlockTransformations(player, pose, data, firstPerson);
                    if (!firstPerson || CarryOnCameraClearance.clearFallback(transformed, CarryOnCameraClearance.itemBounds(item))) {
                        item.submit(transformed, collector, light, OverlayTexture.NO_OVERLAY, 0);
                    }
                }
            } else if (data.isCarrying(CarryOnData.CarryType.ENTITY)) {
                Entity carried = getTrackedDisplayEntity(player, data);
                if (carried != null && !(carried instanceof Player)) {
                    if (firstPerson) CarryRenderHelper.setupEntityTransformations(player, pose, data, true);
                    else applyFallbackEntityTransform(player, pose, data, carried);
                    if (!firstPerson || CarryOnCameraClearance.clearFallback(pose, CarryOnCameraClearance.entityBounds(
                            SizeHelper.getEntityWidth(carried), SizeHelper.getEntityHeight(carried)))) {
                        prepareDisplayEntity(carried, collector, light, mc).accept(pose);
                    }
                }
            }
        } catch (RuntimeException e) {
            // 可能已经写入部分节点，不能再重试提交。
            (firstPerson ? CarryOnRenderErrors.Stage.FIRST_PERSON : CarryOnRenderErrors.Stage.FALLBACK).warn(e);
        }
    }

    private static void applyFallbackEntityTransform(Player player, PoseStack pose, CarryOnData data, Entity carried) {
        // 上游 helper 会清零缓存实体的位置历史和朝向。只借用矩阵，把这些字段还原。
        double oldX = carried.xo, oldY = carried.yo;
        float yaw = carried.getYRot(), pitch = carried.getXRot(), headYaw = carried.getYHeadRot();
        float oldYaw = carried.yRotO, oldPitch = carried.xRotO;
        LivingEntity living = carried instanceof LivingEntity entity ? entity : null;
        float oldHeadYaw = living == null ? 0 : living.yHeadRotO;
        try {
            CarryRenderHelper.setupEntityTransformations(player, pose, data, false);
        } finally {
            carried.xo = oldX;
            carried.yo = oldY;
            carried.setYRot(yaw);
            carried.setXRot(pitch);
            carried.setYHeadRot(headYaw);
            carried.yRotO = oldYaw;
            carried.xRotO = oldPitch;
            if (living != null) living.yHeadRotO = oldHeadYaw;
        }
    }

    private static ItemStackRenderState prepareBlockItem(Player player, Minecraft mc) {
        var item = new ItemStackRenderState();
        var template = CarryRenderHelper.getRenderItemStack(player);
        if (template == null) throw new IllegalStateException("Missing carried block item template");
        mc.getItemModelResolver().updateForTopItem(item, template.create(), ItemDisplayContext.NONE, player.level(), null, 0);
        return item;
    }

    private static Entity getTrackedDisplayEntity(Player player, CarryOnData data) {
        // 各提交路径都先登记所有者，准备失败或玩家离开时也能释放上游缓存。
        DISPLAY_CACHE.track(player, data.getContentNbt());
        return CarryRenderHelper.getRenderEntity(player);
    }

    @SuppressWarnings("unchecked")
    private static <S extends EntityRenderState> Consumer<PoseStack> prepareDisplayEntity(
            Entity carried, SubmitNodeCollector collector, int light, Minecraft mc) {
        // 仅给不进世界的展示实体设置提取所需的 ID，不改缓存中的头身姿态或受伤状态。
        carried.setId(-1);
        var dispatcher = mc.getEntityRenderDispatcher();
        // 展示副本不参与世界 tick；用玩家的插值进度会把同一段旧姿态每刻重播一遍。
        S state = (S) dispatcher.extractEntity(carried, 1.0f);
        CarryOnDisplayPose.prepare(state, light);
        EntityRenderer<?, ? super S> renderer = dispatcher.getRenderer(state);
        return pose -> {
            if (!MaidRenderBridge.renderIfAvailable(carried, state, 1.0f, pose, collector, light)) {
                renderer.submit(state, pose, collector, new CameraRenderState());
            }
        };
    }

    record PreparedAttachment(BlockState blockState, float width, float height, float scale, float yaw,
                                      CarryOnCameraClearance.Bounds bounds,
                                      Consumer<PoseStack> submit) {}
}
