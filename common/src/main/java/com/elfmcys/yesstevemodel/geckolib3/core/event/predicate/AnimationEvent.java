package com.elfmcys.yesstevemodel.geckolib3.core.event.predicate;

import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.PredicateBasedController;
import com.elfmcys.yesstevemodel.geckolib3.model.provider.data.EntityModelData;
import org.jetbrains.annotations.NotNull;

public class AnimationEvent<T extends AnimatableEntity<?>> {

    private final T animatable;

    private final float limbSwing;

    private final float limbSwingAmount;

    private final int tickCount;

    private final float partialTick;

    private final float frameTime;

    private final boolean isMoving;

    private final boolean controllerUpdatePass;
    private final boolean firstPersonBody;

    public float currentTick;

    private final EntityModelData modelData;

    public PredicateBasedController<T> controller;

    public AnimationEvent(T animatable, float limbSwing, float limbSwingAmount, int tickCount, float partialTick,
                          float frameTime, boolean isMoving, boolean controllerUpdatePass, @NotNull EntityModelData modelData) {
        this(animatable, limbSwing, limbSwingAmount, tickCount, partialTick, frameTime, isMoving,
                controllerUpdatePass, false, modelData);
    }

    public AnimationEvent(T animatable, float limbSwing, float limbSwingAmount, int tickCount, float partialTick,
                          float frameTime, boolean isMoving, boolean controllerUpdatePass, boolean firstPersonBody,
                          @NotNull EntityModelData modelData) {
        this.animatable = animatable;
        this.limbSwing = limbSwing;
        this.limbSwingAmount = limbSwingAmount;
        this.tickCount = tickCount;
        this.partialTick = partialTick;
        this.frameTime = frameTime;
        this.currentTick = tickCount + frameTime;
        this.isMoving = isMoving;
        this.controllerUpdatePass = controllerUpdatePass;
        this.firstPersonBody = firstPersonBody;
        this.modelData = modelData;
    }

    public float getCurrentTick() {
        return this.currentTick;
    }

    public T getAnimatable() {
        return this.animatable;
    }

    public float getLimbSwing() {
        return this.limbSwing;
    }

    public float getLimbSwingAmount() {
        return this.limbSwingAmount;
    }

    public int getTickCount() {
        return this.tickCount;
    }

    public float getPartialTick() {
        return this.partialTick;
    }

    public float getFrameTime() {
        return this.frameTime;
    }

    public boolean isMoving() {
        return this.isMoving;
    }

    /** 本次事件来自控制器更新阶段，推进仍受动画刷新条件控制。 */
    public boolean isControllerUpdatePass() {
        return this.controllerUpdatePass;
    }

    /** 第一人称世界身体视图，在控制器更新和渲染姿态求值时都可使用。 */
    public boolean isFirstPersonBody() {
        return this.firstPersonBody;
    }

    public PredicateBasedController<T> getController() {
        return this.controller;
    }

    public void setController(PredicateBasedController<T> controller) {
        this.controller = controller;
    }

    @NotNull
    public EntityModelData getModelData() {
        return this.modelData;
    }
}
