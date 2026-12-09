package rip.ysm.compat.carryon;

import org.junit.jupiter.api.Test;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarryOnViewTest {
    @Test
    void flyingBodiesUseTheSameGripEligibilityAsStandingBodies() {
        assertTrue(CarryOnHandPlacement.supportsHandPlacement(Pose.STANDING, true, false));
        assertTrue(CarryOnHandPlacement.supportsHandPlacement(Pose.FALL_FLYING, true, false));
        assertFalse(CarryOnHandPlacement.supportsHandPlacement(Pose.FALL_FLYING, true, true));
        assertFalse(CarryOnHandPlacement.supportsHandPlacement(Pose.FALL_FLYING, false, false));
        assertFalse(CarryOnHandPlacement.supportsHandPlacement(Pose.SWIMMING, true, false));
    }

    @Test
    void restoresUpstreamHandCancellationIncludingScriptExceptions() {
        assertFalse(CarryOnCompat.suppressHands(false, HumanoidArm.RIGHT, true, true));
        assertTrue(CarryOnCompat.suppressHands(true, HumanoidArm.RIGHT, true, true));
        assertTrue(CarryOnCompat.suppressHands(true, HumanoidArm.LEFT, true, false));
        assertFalse(CarryOnCompat.suppressHands(true, HumanoidArm.RIGHT, true, false));
        assertFalse(CarryOnCompat.suppressHands(true, HumanoidArm.LEFT, false, true));
    }
    @Test
    void excludesOnlyTheLocalFirstPersonWorldView() {
        assertTrue(CarryOnCompat.isLocalFirstPersonWorld(true, true, false));
        assertFalse(CarryOnCompat.isLocalFirstPersonWorld(true, false, false));
        assertFalse(CarryOnCompat.isLocalFirstPersonWorld(true, true, true));
        assertFalse(CarryOnCompat.isLocalFirstPersonWorld(false, true, false));
    }

    @Test
    void bodyGripSuppressesCameraFallbackOnlyForCurrentFrame() {
        CarryOnCompat.resetFirstPersonSubmission();
        try {
            assertTrue(CarryOnCompat.needsFirstPersonFallback());
            CarryOnCompat.markFirstPersonBodySubmitted();
            assertFalse(CarryOnCompat.needsFirstPersonFallback());
            CarryOnCompat.resetFirstPersonSubmission();
            assertTrue(CarryOnCompat.needsFirstPersonFallback());
        } finally {
            CarryOnCompat.resetFirstPersonSubmission();
        }
    }
}
