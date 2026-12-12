package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.capability.PlayerCapability;
import com.elfmcys.yesstevemodel.client.bridge.RenderBridge;
import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.client.entity.PlayerPreviewEntity;
import com.elfmcys.yesstevemodel.client.renderer.layer.CustomPlayerArmorLayer;
import com.elfmcys.yesstevemodel.client.renderer.layer.CustomPlayerElytraLayer;
import com.elfmcys.yesstevemodel.client.renderer.layer.CustomPlayerItemInHandLayer;
import com.elfmcys.yesstevemodel.client.renderer.layer.CustomPlayerParrotLayer;
import com.elfmcys.yesstevemodel.event.api.SpecialPlayerRenderEvent;
import com.elfmcys.yesstevemodel.geckolib3.geo.GeoReplacedEntityRenderer;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.NotNull;
import rip.ysm.compat.firstperson.FirstPersonCompat;
import rip.ysm.compat.gun.swarfare.SWarfareCompat;
import rip.ysm.compat.touhoulittlemaid.TouhouLittleMaidCompat;

public class CustomPlayerRenderer extends GeoReplacedEntityRenderer<Player, CustomPlayerEntity> {

    private Identifier currentTexture;

    @Override
    protected Runnable applyRenderPose(CustomPlayerEntity entity, AnimatedGeoModel model,
                                       PoseStack pose, int light, float partialTick, RenderType renderType) {
        Runnable restoreAttachmentPose = PlayerAttachmentRenderBridge.get().submitAttachmentAndApplyPose(entity.getEntity(), model, pose,
                getCurrentCollector(), getLayerRenderState(), light, partialTick, renderType != null);
        boolean prepared = false;
        try {
            Runnable restoreVisibility = FirstPersonCompat.bodyVisibility(getLayerRenderState()).applyTo(model);
            prepared = true;
            if (restoreAttachmentPose == null) return restoreVisibility;
            if (restoreVisibility == null) return restoreAttachmentPose;
            return () -> {
                try {
                    restoreVisibility.run();
                } finally {
                    restoreAttachmentPose.run();
                }
            };
        } finally {
            if (!prepared && restoreAttachmentPose != null) restoreAttachmentPose.run();
        }
    }

    public CustomPlayerRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayerRenderer(new CustomPlayerItemInHandLayer(context));
        // 实验性鞘翅层：按官方装备资源与动画定位矩阵提交，独立于模型自身的飞行动画。
        addLayerRenderer(new CustomPlayerElytraLayer(context));
        addLayerRenderer(new CustomPlayerParrotLayer(context));
        addLayerRenderer(new CustomPlayerArmorLayer(context));
    }

    /**
     * 26.3 port: 原 render(Player, ...)（MultiBufferSource 立即渲染）改为 submit 体系入口，
     * 由 mixin 在 EntityRenderDispatcher.submit 处调用；返回 true 表示已接管本次玩家渲染。
     */
    public boolean renderPlayer(Player player, float partialTick, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, AvatarRenderState vanillaState) {
        PlayerCapability capability;
        if (SWarfareCompat.isPlayerAiming(player) || (capability = PlayerCapability.get(player).orElse(null)) == null) {
            return false;
        }
        capability.tickModel();
        SpecialPlayerRenderEvent renderEvent = new SpecialPlayerRenderEvent(player, capability, capability.getModelId());
        this.currentTexture = renderEvent.getTextureLocation();
        if (!SpecialPlayerRenderEvent.post(renderEvent)) {
            return false;
        }
        PlayerPreviewView.Rotation portrait = PlayerPreviewView.portraitRotation(vanillaState);
        boolean isPaperdoll = PlayerPreviewView.isPaperdoll(vanillaState);
        boolean isGuiPreview = portrait != null || isPaperdoll;
        // 肖像和纸娃娃沿用 GUI 提交的满亮度，只有世界中的玩家需要重新采样光照。
        int renderLight = isGuiPreview ? vanillaState.lightCoords
                : this.entityRenderDispatcher.getPackedLightCoords(player, partialTick);
        setCurrentCollector(submitNodeCollector);
        setLayerRenderState(vanillaState);
        GeoBufferSource bufferSource = new GeoBufferSource();
        setCurrentRTB(bufferSource);
        boolean oldPreview = RenderBridge.preview;
        boolean oldExtraPlayer = RenderBridge.extraPlayer;
        if (portrait != null) {
            RenderBridge.preview = true;
        }
        if (isPaperdoll) {
            RenderBridge.extraPlayer = true;
        }
        float oldBodyRot = 0.0f, oldBodyRotO = 0.0f, oldYRot = 0.0f, oldYRotO = 0.0f,
                oldXRot = 0.0f, oldXRotO = 0.0f, oldHeadRot = 0.0f, oldHeadRotO = 0.0f;
        // 只有肖像预览临时覆盖视线；纸娃娃的动画和搬运物仍以真实朝向为输入。
        if (portrait != null) {
            float bodyRot = portrait.bodyYaw();
            float xRot = portrait.pitch();
            float yRot = bodyRot + portrait.relativeHeadYaw();
            oldBodyRot = player.yBodyRot;
            oldBodyRotO = player.yBodyRotO;
            oldYRot = player.getYRot();
            oldYRotO = player.yRotO;
            oldXRot = player.getXRot();
            oldXRotO = player.xRotO;
            oldHeadRot = player.yHeadRot;
            oldHeadRotO = player.yHeadRotO;
            player.yBodyRot = bodyRot;
            player.yBodyRotO = bodyRot;
            player.setYRot(yRot);
            player.yRotO = yRot;
            player.setXRot(xRot);
            player.xRotO = xRot;
            player.yHeadRot = yRot;
            player.yHeadRotO = yRot;
        }
        try {
            var animation = isGuiPreview && FirstPersonCompat.isLoaded() && player == Minecraft.getInstance().player
                    ? capability.preparePreviewAnimation() : capability;
            renderEntityWithTexture(animation, renderEvent.getTextureLocation(), player.getYRot(), partialTick, poseStack, bufferSource, renderLight);
        } finally {
            RenderBridge.preview = oldPreview;
            RenderBridge.extraPlayer = oldExtraPlayer;
            if (portrait != null) {
                player.yBodyRot = oldBodyRot;
                player.yBodyRotO = oldBodyRotO;
                player.setYRot(oldYRot);
                player.yRotO = oldYRotO;
                player.setXRot(oldXRot);
                player.xRotO = oldXRotO;
                player.yHeadRot = oldHeadRot;
                player.yHeadRotO = oldHeadRotO;
            }
        }
        bufferSource.flush(submitNodeCollector, poseStack);
        return true;
    }

    public boolean shouldShowName(Player entity) {
        Minecraft minecraft;
        LocalPlayer localPlayer;
        double dDistanceToSqr = this.entityRenderDispatcher.distanceToSqr(entity);
        float nameRenderDistance = entity.isDiscrete() ? 32.0f : 64.0f;
        if (dDistanceToSqr >= nameRenderDistance * nameRenderDistance || (localPlayer = (minecraft = Minecraft.getInstance()).player) == null) {
            return false;
        }
        boolean isVisible = !entity.isInvisibleTo(localPlayer);
        if (entity != localPlayer) {
            Team team = entity.getTeam();
            Team team2 = localPlayer.getTeam();
            if (team != null) {
                switch (team.getNameTagVisibility()) {
                    case ALWAYS:
                        return isVisible;
                    case NEVER:
                        return false;
                    case HIDE_FOR_OTHER_TEAMS:
                        return team2 == null ? isVisible : team.isAlliedTo(team2) && (team.canSeeFriendlyInvisibles() || isVisible);
                    case HIDE_FOR_OWN_TEAM:
                        return team2 == null ? isVisible : !team.isAlliedTo(team2) && isVisible;
                    default:
                        throw new IncompatibleClassChangeError();
                }
            }
        }
        return !Minecraft.getInstance().gui.hud.isHidden() && entity != minecraft.getCameraEntity() && isVisible && !entity.isVehicle();
    }

    @NotNull
    public Identifier getTextureLocation(Player player) {
        return this.currentTexture == null ? PlayerCapability.get(player).map((cap) -> cap.getTextureLocation()).orElse(MissingTextureAtlasSprite.getLocation()) : this.currentTexture;
    }

    public void renderNameTag(Player player, Component component, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, CameraRenderState camera, AvatarRenderState state) {
        // 26.3 port（2026.11.02 核实，无需再实现）：名牌与计分板副标题都由 vanilla
        // {@link EntityRenderer#submitNameDisplay} 按渲染状态提交——
        // {@code EntityRenderer#extractNameTags} 除了 state.nameTag 还会写
        // {@code state.scoreText = entity.belowNameDisplay()}（= displayObjective BELOW_NAME 的分数行），
        // 提交时 submitNameDisplay -> submitNameTag(..., offset, scoreText, ...) 与 nameTag 一起画出来。
        // 本项目的 EntityRenderDispatcherMixin 在接管模型时也会经 EntityRendererInvoker 手动补提交
        // submitNameDisplay，故这里只需屏蔽预览实体（1.20.1 语义）。
        if (PlayerPreviewEntity.isPreviewPlayer(player)) {
            return;
        }
    }

    @Override
    public void setupRotations(Player player, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTicks) {
        float correction = PlayerPreviewView.paperdollYawCorrection(getLayerRenderState(), rotationYaw);
        if (correction != 0.0f) {
            poseStack.rotateDegrees(Axis.YP, correction);
        }
        super.setupRotations(player, poseStack, ageInTicks, rotationYaw, partialTicks);
        Entity vehicle = player.getVehicle();
        if (TouhouLittleMaidCompat.isSimplePlanesEntity(vehicle) || TouhouLittleMaidCompat.isImmersiveAircraftEntity(vehicle)) {
            poseStack.translate(0.0d, 0.5d, 0.0d);
        }
    }
}
