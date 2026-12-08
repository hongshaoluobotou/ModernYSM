package com.elfmcys.yesstevemodel.capability;

import com.elfmcys.yesstevemodel.client.animation.molang.struct.RoamingStruct;
import com.elfmcys.yesstevemodel.client.animation.molang.struct.RoamingSyncBatch;
import rip.ysm.api.env.EnvType;
import rip.ysm.api.env.Environment;
import rip.ysm.compat.bettercombat.BetterCombatCompat;
import rip.ysm.compat.firstperson.FirstPersonCompat;
import com.elfmcys.yesstevemodel.client.entity.PlayerEntityFrameState;
import com.elfmcys.yesstevemodel.client.entity.LivingAnimatable;
import com.elfmcys.yesstevemodel.client.model.ModelAssembly;
import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.event.predicate.AnimationEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.value.IValue;
import com.elfmcys.yesstevemodel.geckolib3.core.processor.IBone;
import com.elfmcys.yesstevemodel.molang.runtime.Int2FloatOpenHashMapStruct;
import com.elfmcys.yesstevemodel.molang.runtime.Struct;
import com.elfmcys.yesstevemodel.network.NetworkHandler;
import com.elfmcys.yesstevemodel.network.message.C2SCompleteFeedbackPacket;
import com.elfmcys.yesstevemodel.network.message.FeedbackData;
import it.unimi.dsi.fastutil.ints.Int2FloatMap;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import it.unimi.dsi.fastutil.ints.Int2FloatMaps;
import it.unimi.dsi.fastutil.ints.Int2FloatOpenHashMap;
import it.unimi.dsi.fastutil.ints.Int2ReferenceOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2FloatArrayMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayFIFOQueue;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Optional;
import java.util.function.Consumer;

@Environment(EnvType.CLIENT)
public class PlayerCapability extends CustomPlayerEntity {
    public static Optional<PlayerCapability> get(Player player) {
        return com.elfmcys.yesstevemodel.capability.impl.PlayerCapabilityImpl.get(player);
    }
    public static Optional<PlayerCapability> get(Entity entity) {
        return com.elfmcys.yesstevemodel.capability.impl.PlayerCapabilityImpl.get(entity);
    }

    private final Int2ReferenceOpenHashMap<MolangVarHolder> molangVarsMap;

    private int currentModelHashId;

    private Struct serverVarContainer;
    private final PreviewAnimation previewAnimation = new PreviewAnimation();

    private boolean hasSeparatePreview() {
        return getEntity() instanceof LocalPlayer && !isVisualOnlyAnimation() && FirstPersonCompat.isLoaded();
    }

    @Override
    public void executeExternalExpression(IValue value, @Nullable Consumer<String> result) {
        executeMirroredExpression(value, result, false);
    }

    private void executeMirroredExpression(IValue value, @Nullable Consumer<String> result, boolean sync) {
        if (!hasSeparatePreview()) {
            super.executeExternalExpression(value, result);
            return;
        }
        super.executeExternalExpression(evaluator -> {
            // 必须在世界表达式实际执行时取旧值，而不是收到包或打开预览时取值。
            Struct roaming = getServerVarContainer();
            Struct before = roaming == null ? null : roaming.copy();
            try {
                return value.evalUnsafe(evaluator);
            } finally {
                previewAnimation.enqueue(sync, preview -> preview.executeExpression(
                        preview.getEvaluationContext().replayWithRoamingSnapshot(value, before), true, false, null));
            }
        }, result);
    }

    /** 服务端来包同时是世界和 GUI 的输入；离线表达式由各自的控制器执行。 */
    public void receiveAnimationExpression(FloatArrayList args) {
        IValue expression = createSyncExpression(new FloatArrayList(args));
        if (expression != null) executeMirroredExpression(expression, null, true);
    }

    /** 本地玩家的 GUI 动画控制器不能消费第一人称世界身体的转场状态。 */
    public PlayerCapability preparePreviewAnimation() {
        awaitAsyncResult();
        return previewAnimation.prepare(this);
    }

    private static final class PreviewAnimation {
        private record PreviewInput(boolean sync, Consumer<PlayerCapability> apply) {}
        private final ArrayDeque<PreviewInput> inputs = new ArrayDeque<>();
        private PreviewPlayerCapability preview;

        private synchronized void enqueue(boolean sync, Consumer<PlayerCapability> apply) {
            // 保持两类输入的先后顺序；频繁的同步事件不能挤掉纸娃娃关闭期间的配置变更。
            int limit = sync ? 32 : 256;
            if (inputs.size() >= limit && inputs.stream().filter(input -> input.sync() == sync).count() >= limit) {
                var it = inputs.iterator();
                while (it.hasNext()) {
                    if (it.next().sync() == sync) {
                        it.remove();
                        break;
                    }
                }
            }
            inputs.addLast(new PreviewInput(sync, apply));
        }

        private synchronized void clear() {
            inputs.clear();
            if (preview != null) {
                preview.clearModel();
                preview = null;
            }
        }

        private PlayerCapability prepare(PlayerCapability source) {
            if (preview == null) preview = new PreviewPlayerCapability(source);
            PlayerCapability target = preview;
            if (target.getModelAssembly() != source.getModelAssembly() || !target.getModelId().equals(source.getModelId())) {
                target.initModelWithTexture(source.getModelId(), source.currentTextureName);
            } else if (!java.util.Objects.equals(target.currentTextureName, source.currentTextureName)) {
                target.setCurrentTexture(source.currentTextureName);
            }
            preview.roaming = source.serverVarContainer == null ? null : source.serverVarContainer.copy();
            synchronized (this) {
                while (!inputs.isEmpty()) inputs.removeFirst().apply().accept(target);
            }
            target.isModelSwitching = source.isModelSwitching;
            target.selectedModelId = source.selectedModelId;
            target.isDisabled = source.isDisabled;
            return target;
        }
    }

    private static final class PreviewPlayerCapability extends PlayerCapability {
        private final PlayerCapability source;
        private Struct roaming;

        private PreviewPlayerCapability(PlayerCapability source) {
            super(source.getEntity(), true, false);
            this.source = source;
        }

        @Override
        public Struct getServerVarContainer() {
            return roaming;
        }

        @Override
        public boolean isVisualOnlyAnimation() {
            return true;
        }

        @Override
        public PlayerEntityFrameState createPositionTracker(Player player) {
            // GUI 的独立求值不能覆盖真实本地玩家的全局头部速度历史。
            return new PlayerEntityFrameState(player, true) {
                @Override
                protected boolean tracksGlobalHeadYaw() {
                    return false;
                }

                @Override
                public boolean isShieldBlocking() {
                    return source.getPositionTracker().isShieldBlocking();
                }
            };
        }

        @Override
        protected AnimationEvent<?> processAnimationImpl(float partialTick, AnimationPhase phase) {
            // 独立推进控制器，再按 GUI 视图求值；不修改世界动画时间线。
            super.processAnimationImpl(partialTick, AnimationPhase.UPDATE_CONTROLLERS);
            return super.processAnimationImpl(partialTick, AnimationPhase.EVALUATE_RENDER_POSE);
        }
    }

    public PlayerCapability(Player player) {
        this(player, player instanceof LocalPlayer, true);
    }

    public PlayerCapability(Player player, boolean isLocalPlayer, boolean isActive) {
        super(player, isLocalPlayer, isActive);
        this.molangVarsMap = new Int2ReferenceOpenHashMap<>(8);
    }

    @Override
    public PlayerEntityFrameState createPositionTracker(Player player) {
        return new PlayerEntityFrameState(player, player instanceof LocalPlayer);
    }

    @Override
    public PlayerEntityFrameState getPositionTracker() {
        return (PlayerEntityFrameState) super.getPositionTracker();
    }

    @Nullable
    public Struct getServerVarContainer() {
        return this.serverVarContainer;
    }

    @Override
    public void onModelLoaded(ModelAssembly context) {
        super.onModelLoaded(context);
        this.currentModelHashId = getModelAssembly().getModelData().getHashId();
    }

    @Override
    public void clearModel() {
        this.currentModelHashId = 0;
        super.clearModel();
    }

    @Override
    public void setCurrentModel(AnimatedGeoModel model) {
        super.setCurrentModel(model);
        MolangVarHolder varHolder = this.molangVarsMap.get(this.currentModelHashId);
        if (varHolder != null && varHolder.currentVars != null) {
            if (isLocalPlayerModel()) {
                this.serverVarContainer = new RoamingStruct(this.currentModelHashId, varHolder.currentVars);
                return;
            } else {
                this.serverVarContainer = new Int2FloatOpenHashMapStruct(varHolder.currentVars);
                return;
            }
        }
        this.serverVarContainer = null;
    }

    @Override
    public void reset() {
        previewAnimation.clear();
        this.serverVarContainer = null;
        super.reset();
    }

    @Override
    public void applyHeadTracking(AnimationEvent<? extends AnimatableEntity<Player>> event, boolean wasAnimEvaluated) {
        super.applyHeadTracking(event, wasAnimEvaluated);
        AnimatedGeoModel model2 = getCurrentModel();
        if (model2 != null && isLocalPlayerModel() && !event.isControllerUpdatePass() && FirstPersonCompat.isLoaded()) {
            if (model2.allHeadBone() != null) {
                model2.allHeadBone().setHidden(FirstPersonCompat.shouldHideHead());
            }
            if (isVisualOnlyAnimation()) return;
            if (model2.viewLocatorBone() != null) {
                FirstPersonCompat.setViewAnchorHeightPixels(model2.viewLocatorBone().getPivotY() * getWidthScale());
            } else if (wasAnimEvaluated && !model2.headBones().isEmpty()) {
                IBone bone = model2.headBones().get(model2.headBones().size() - 1);
                FirstPersonCompat.setViewAnchorHeightPixels(bone == null ? 24.0f : bone.getPivotY() * getWidthScale());
            }
        }
    }

    @Override
    public void resetHeadTracking(boolean wasAnimEvaluated) {
        super.resetHeadTracking(wasAnimEvaluated);
        AnimatedGeoModel model2 = getCurrentModel();
        if (model2 != null && isLocalPlayerModel()) {
            if ((FirstPersonCompat.isLoaded() || BetterCombatCompat.isLoaded()) && model2.allHeadBone() != null) {
                model2.allHeadBone().setHidden(false);
            }
        }
    }

    public void updateMolangVars(int i, Int2FloatOpenHashMap int2FloatOpenHashMap) {
        MolangVarHolder varHolder = this.molangVarsMap.computeIfAbsent(i, i2 -> {
            return new MolangVarHolder();
        });
        if (isLocalPlayerModel()) {
            if (varHolder.currentVars == null) {
                varHolder.currentVars = int2FloatOpenHashMap;
                varHolder.applyPendingDeltas();
                if (i == this.currentModelHashId) {
                    this.serverVarContainer = new RoamingStruct(i, int2FloatOpenHashMap);
                    clearAnimationControllers();
                    return;
                }
                return;
            }
            return;
        }
        varHolder.currentVars = int2FloatOpenHashMap;
        varHolder.applyPendingDeltas();
        if (i == this.currentModelHashId) {
            this.serverVarContainer = new Int2FloatOpenHashMapStruct(int2FloatOpenHashMap);
        }
    }

    public boolean hasMolangVars(int i) {
        return this.molangVarsMap.containsKey(i);
    }

    private void applyMolangDelta(int i, Int2FloatMap int2FloatMap) {
        if (i == this.currentModelHashId && this.entity.getVehicle() != null && this.entity.getVehicle().getFirstPassenger() == this.entity) {
            VehicleCapability.get(this.entity.getVehicle()).ifPresent(cap -> {
                cap.updateFloatMap(int2FloatMap);
            });
        }
    }

    public void enqueueMolangDelta(int i, Int2FloatMap int2FloatMap) {
        if (!isLocalPlayerModel() && !int2FloatMap.isEmpty()) {
            MolangVarHolder varHolder = this.molangVarsMap.computeIfAbsent(i, i2 -> {
                return new MolangVarHolder();
            });
            if (varHolder.currentVars != null) {
                varHolder.currentVars.putAll(int2FloatMap);
            } else {
                varHolder.pendingDeltas.enqueue(int2FloatMap);
            }
            applyMolangDelta(i, int2FloatMap);
        }
    }

    public void tickAnimations() {
        if (isLocalPlayerModel() && this.currentModelHashId != 0) {
            Struct struct = this.serverVarContainer;
            if (struct instanceof RoamingStruct roamingStruct) {
                if (roamingStruct.hasPendingChanges()) {
                    RoamingSyncBatch syncBatch = roamingStruct.consumePendingBoneData();
                    applyMolangDelta(syncBatch.modelHashId(), syncBatch.changedVariables());
                    String[] strArr = new String[syncBatch.changedVariables().size()];
                    float[] fArr = new float[syncBatch.changedVariables().size()];
                    int i = 0;
                    ObjectIterator it = Int2FloatMaps.fastIterable(syncBatch.changedVariables()).iterator();
                    while (it.hasNext()) {
                        Int2FloatMap.Entry entry = (Int2FloatMap.Entry) it.next();
                        String str = StringPool.getString(entry.getIntKey());
                        if (str.length() <= RoamingStruct.MAX_VAR_NAME_LENGTH) {
                            strArr[i] = str;
                            fArr[i] = entry.getFloatValue();
                        } else {
                            strArr[i] = StringPool.EMPTY;
                            fArr[i] = 0.0f;
                        }
                        i++;
                    }
                    NetworkHandler.sendToServer(new C2SCompleteFeedbackPacket(new FeedbackData(this.currentModelHashId, new Object2FloatArrayMap(strArr, fArr), null, this.entity.getId())));
                }
            }
        }
    }

    public void copyFrom(PlayerCapability playerCapability) {
        this.molangVarsMap.putAll(playerCapability.molangVarsMap);
        initModelWithTexture(playerCapability.getModelId(), playerCapability.currentTextureName);
        setForceDisabled(playerCapability.isForceDisabled());
        playerCapability.molangVarsMap.clear();
        playerCapability.serverVarContainer = null;
    }

    @Override
    @NotNull
    public LivingAnimatable<Player>.TexturedModelWrapper buildRenderShape(ModelAssembly modelAssembly, boolean isActive) {
        return new TexturedModelWrapper(modelAssembly, isActive, true, true, 600);
    }

    private static class MolangVarHolder {

        public volatile Int2FloatOpenHashMap currentVars;

        public final ObjectArrayFIFOQueue<Int2FloatMap> pendingDeltas = new ObjectArrayFIFOQueue<>(4);

        private MolangVarHolder() {
        }

        public void applyPendingDeltas() {
            while (!this.pendingDeltas.isEmpty()) {
                this.currentVars.putAll(this.pendingDeltas.dequeue());
            }
        }
    }
}
