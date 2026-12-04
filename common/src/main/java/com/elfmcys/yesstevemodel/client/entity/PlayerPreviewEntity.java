package com.elfmcys.yesstevemodel.client.entity;

import com.elfmcys.yesstevemodel.client.event.ClientTickEvent;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.client.animation.AnimationTracker;
import com.elfmcys.yesstevemodel.client.animation.molang.PhysicsManager;
import com.elfmcys.yesstevemodel.geckolib3.core.event.predicate.AnimationEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.util.log.ILogger;
import com.mojang.authlib.GameProfile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

public class PlayerPreviewEntity extends com.elfmcys.yesstevemodel.capability.PlayerCapability implements IPreviewAnimatable {

    // 26.3 port: 1.20.1 的 GUI 预览直接调 GeoReplacedEntityRenderer.renderEntity(animatable)，不经过
    // PlayerCapability 查找；26.3 PiP 路径走 dispatcher.submit → ReplacePlayerRenderEvent →
    // PlayerCapability.get(DummyPlayer)，若无此登记表会新建一个空 Capability（无模型）→ 预览永远画原版皮肤。
    // 这里按 DummyPlayer 的 UUID 登记"预览实体包装器"，PlayerCapabilityClientStore 对预览玩家返回该包装器。
    private static final java.util.concurrent.ConcurrentHashMap<UUID, PlayerPreviewEntity> PREVIEW_WRAPPERS =
            new java.util.concurrent.ConcurrentHashMap<>();

    private final AnimationTracker animationStateMachine;

    private boolean customAnimationActive;
    private boolean modelCard;

    public PlayerPreviewEntity() {
        super(new DummyPlayer(), false, false);
        PREVIEW_WRAPPERS.put(this.entity.getUUID(), this);
        this.animationStateMachine = new AnimationTracker();
    }

    public static PlayerPreviewEntity getWrapper(Player player) {
        return player == null ? null : PREVIEW_WRAPPERS.get(player.getUUID());
    }


    @Override
    public void resetModel() {
        this.modelCard = false;
        this.animationStateMachine.setQueuedAnimation(StringPool.EMPTY);
        this.animationStateMachine.setCurrentAnimation(StringPool.EMPTY);
        this.animationStateMachine.setPreviousAnimation(StringPool.EMPTY);
        this.customAnimationActive = false;
        super.resetModel();
    }

    public void markModelCard() {
        this.modelCard = true;
    }

    public boolean isModelCard() {
        return this.modelCard;
    }

    @Override
    @NotNull
    public AnimationTracker getAnimationStateMachine() {
        return this.animationStateMachine;
    }

    @Override
    public PhysicsManager getPhysicsManager() {
        return this.physicsManager;
    }

    @Override
    public void setCustomAnimationActive(boolean active) {
        this.customAnimationActive = active;
    }

    @Override
    public boolean isDebugMode() {
        return true;
    }

    @Override
    public boolean shouldRenderOverlay() {
        return this.customAnimationActive;
    }

    @Override
    public int getRefreshRate() {
        return ClientTickEvent.getRefreshRate();
    }

    @Override
    public boolean hasCustomTexture() {
        return true;
    }

    @Override
    public AnimationEvent<?> processAnimationImpl(float partialTick, boolean isFirstPerson) {
        Entity entity2 = this.entity;
        if ((entity2 instanceof DummyPlayer) && !((DummyPlayer) entity2).ensureLevel()) {
            return null;
        }
        return super.processAnimationImpl(partialTick, isFirstPerson);
    }

    public static boolean isPreviewPlayer(Player player) {
        return player instanceof DummyPlayer;
    }

    @Override
    public boolean shouldSkipAnimation(AnimationEvent<?> event) {
        return true;
    }

    @Override
    public ILogger getLogger() {
        return null;
    }

    @Override
    @NotNull
    public LivingAnimatable<Player>.TexturedModelWrapper buildRenderShape(ModelAssembly modelAssembly, boolean isActive) {
        return new TexturedModelWrapper(modelAssembly, isActive, false, true, 300);
    }

    private static class DummyPlayer extends AbstractClientPlayer {
        // 26.3: 预览实体不进入 world，没有实体 ID；26.3 的 LivingEntityRenderer#extractRenderState
        // （ItemModelResolver.updateForLiving）要求 getId() 非 0，这里用高位段避免与真实实体 ID 冲突。
        private static final java.util.concurrent.atomic.AtomicInteger ID_COUNTER =
                new java.util.concurrent.atomic.AtomicInteger(0x40000000);

        public DummyPlayer() {
            super(Minecraft.getInstance().level, createGameProfile());
            setId(ID_COUNTER.incrementAndGet());
        }

        private static GameProfile createGameProfile() {
            UUID uuidRandomUUID = UUID.randomUUID();
            return new GameProfile(uuidRandomUUID, "ysm_" + uuidRandomUUID.toString().replace('-', '_'));
        }

        public boolean isSpectator() {
            return false;
        }

        public boolean isCreative() {
            return false;
        }

        public boolean ensureLevel() {
            ClientLevel clientLevel = Minecraft.getInstance().level;
            if (clientLevel != null) {
                setLevel(clientLevel);
                return true;
            }
            return false;
        }
    }
}
