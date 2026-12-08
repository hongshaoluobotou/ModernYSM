package rip.ysm.compat.firstperson;

import com.elfmcys.yesstevemodel.client.animation.molang.functions.ysm.FirstPersonModHide;
import com.elfmcys.yesstevemodel.geckolib3.core.AnimatableEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.Animation;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.AnimationController;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.AnimationState;
import com.elfmcys.yesstevemodel.geckolib3.core.builder.ILoopType;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.AnimationControllerRuntime;
import com.elfmcys.yesstevemodel.geckolib3.core.event.predicate.AnimationEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.keyframe.BoneAnimation;
import com.elfmcys.yesstevemodel.geckolib3.core.keyframe.bone.TransitionKeyFrame;
import com.elfmcys.yesstevemodel.geckolib3.core.keyframe.bone.Vector3v;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.context.AnimationContext;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.value.FloatValue;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.value.IValue;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel;
import com.elfmcys.yesstevemodel.geckolib3.model.provider.data.EntityModelData;
import com.elfmcys.yesstevemodel.geckolib3.util.TicksInterpolator;
import com.elfmcys.yesstevemodel.resource.models.GeometryDescription;
import it.unimi.dsi.fastutil.objects.Object2ReferenceMaps;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import org.apache.commons.lang3.tuple.Pair;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FirstPersonControllerViewTest {
    @Test
    void firstPersonTransitionDoesNotHideTheSameFramePreview() {
        IValue hide = eval -> new FirstPersonModHide().eval((AnimationContext<Player>) eval.entity());
        var controller = new AnimationController("visible", new AnimationState[]{
                state("visible", "hidden", hide),
                state("hidden", "visible", eval -> !hide.evalAsBoolean(eval))
        });
        var world = new TestAnimation(controller);
        var preview = new TestAnimation(controller);
        world.advance(false);
        preview.advance(false);
        world.advance(true);
        preview.advance(false);
        assertEquals("hidden", world.getAnimationData().getAnimationControllerByName("view").getCurrentAnimation());
        assertEquals("visible", preview.getAnimationData().getAnimationControllerByName("view").getCurrentAnimation());
        assertEquals(0, world.getBone(StringPool.computeIfAbsent("Body")).getScaleX(), 0.0001f);
        assertEquals(1, preview.getBone(StringPool.computeIfAbsent("Body")).getScaleX(), 0.0001f);
    }

    private static AnimationState state(String name, String next, IValue condition) {
        return new AnimationState(name, new Pair[]{Pair.of(name, FloatValue.ONE)},
                new Pair[]{Pair.of(next, condition)}, new String[0], new IValue[0], new IValue[0],
                new TicksInterpolator(0), false);
    }

    private static final class TestAnimation extends AnimatableEntity<Player> {
        private final AnimationController controller;
        private float tick;

        TestAnimation(AnimationController controller) {
            super(null);
            this.controller = controller;
            var locators = new String[35][];
            Arrays.setAll(locators, i -> new String[0]);
            var geo = new GeoModel(new GeoBone[]{new GeoBone("Body", false, false, false, 0, 0, 0, 0, 0, 0)},
                    locators, new boolean[3], new GeometryDescription("test", 16, 16, 1, 1, new double[3]), new boolean[1]);
            initAnimationControllers(geo, Object2ReferenceMaps.emptyMap());
        }

        void advance(boolean body) {
            var data = new EntityModelData();
            var event = new AnimationEvent<AnimatableEntity<Player>>(this, 0, 0, 0, 0, 0, false, true, body, data);
            event.currentTick = ++tick;
            getEvaluationContext().tickAnimation(event, new AnimationContext<Player>(null, this, event, data), true, true);
        }

        @Override public int getRefreshRate() { return 60; }
        @Override public Identifier getTextureLocation() { return null; }
        @Override public boolean isModelReady() { return true; }
        @Override public float getHeightScale() { return 1; }
        @Override public float getWidthScale() { return 1; }
        @Override public AnimationController getAnimationEntries(String name) { return controller; }
        @Override public void registerAnimationControllers() { addAnimationController(new AnimationControllerRuntime<>(this, "view", 0)); }

        @Override public Animation getAnimation(String name) {
            float scale = name.equals("hidden") ? 0 : 1;
            var value = new Vector3v(scale, scale, scale);
            return new Animation(name, 20, ILoopType.EDefaultLoopTypes.LOOP, null, null, null, null,
                    new BoneAnimation[]{new BoneAnimation("Body", List.of(), List.of(), List.of(new TransitionKeyFrame(20, value, value)))},
                    new com.elfmcys.yesstevemodel.geckolib3.core.keyframe.event.EventKeyFrame[0],
                    new com.elfmcys.yesstevemodel.geckolib3.core.event.ParticleEventKeyFrame[0],
                    new com.elfmcys.yesstevemodel.geckolib3.core.keyframe.event.EventKeyFrame[0]);
        }
    }
}
