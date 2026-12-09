package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.geckolib3.core.processor.IBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoBone;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarryOnArmTest {
    private static final float EPSILON = 0.0001f;

    @Test
    void preservesSegmentLengthsAndBendSide() {
        var shoulder = new Vector3f();
        var elbow = new Vector3f(0, -1, 0);
        var wrist = new Vector3f(0, -1, -1);
        var target = new Vector3f(0.2f, 0, -1.4f);
        var result = CarryOnArm.elbowTarget(shoulder, elbow, wrist, target, 1);

        assertNotNull(result);
        assertEquals(1, result.distance(shoulder), EPSILON);
        assertEquals(1, result.distance(target), EPSILON);
        assertTrue(result.y < 0);
    }

    @Test
    void clampsUnreachableTargetsWithoutStretching() {
        var shoulder = new Vector3f();
        var elbow = new Vector3f(0, -1, 0);
        var wrist = new Vector3f(0, -2, 0);
        var target = new Vector3f(0, 0, -30);
        var result = CarryOnArm.elbowTarget(shoulder, elbow, wrist, target, 1);

        assertNotNull(result);
        assertTrue(result.isFinite());
        assertEquals(1, result.length(), EPSILON);
        assertEquals(1, result.distance(new Vector3f(0, 0, -2)), EPSILON);
    }

    @Test
    void rejectsDegenerateChains() {
        var origin = new Vector3f();
        assertNull(CarryOnArm.elbowTarget(origin, origin, origin, new Vector3f(0, 0, 1), 1));
    }

    @Test
    void aimsThroughExtraHandBoneAndRestoresTheAnimatedPose() {
        var upper = bone("RightArm", 0);
        var fore = bone("RightForeArm", -16);
        var extraHand = bone("RightHand3", -28);
        var locator = bone("RightHandLocator", -32);
        locator.setScaleX(0);
        locator.setScaleY(0);
        locator.setScaleZ(0);
        upper.setRotationX(0.25f);
        fore.setRotationX(0.45f);
        var arm = new CarryOnArm(List.<IBone>of(upper, fore, extraHand, locator), "Right");
        var before = arm.hand();
        var target = new Vector3f(-0.6f, -0.9f, -0.8f);

        var restore = arm.aim(target, -1);
        assertNotNull(restore);
        assertEquals(0, arm.hand().distance(target), EPSILON);
        assertEquals(0, locator.getScaleX(), EPSILON);
        restore.run();
        assertEquals(0, arm.hand().distance(before), EPSILON);
    }

    private static AnimatedGeoBone bone(String name, float y) {
        var bone = new GeoBone(name, false, false, false, 0, y, 0, 0, 0, 0);
        return new AnimatedGeoBone(bone, new float[12], 0, new float[4], 0);
    }

    @Test
    void shortArmLimitsOutwardJumpOffsetButAllowsInwardMotion() {
        var grip = new Vector3f(0, -0.29f, 0);
        assertEquals(0.1f, CarryOnArm.limitOffset(grip, new Vector3f(0, -0.1f, 0), 0.3f), EPSILON);
        assertEquals(1, CarryOnArm.limitOffset(grip, new Vector3f(0, 0.1f, 0), 0.3f), EPSILON);
        assertEquals(0, CarryOnArm.limitOffset(grip, new Vector3f(0, -0.1f, 0), 0.2f), EPSILON);
    }
}
