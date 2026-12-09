package rip.ysm.compat.carryon;

import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarryOnMotionTest {
    @Test
    void viewsReadTheSamePoseWithoutAdvancingOrMutatingIt() {
        var motion = new CarryOnMotion();
        motion.advance(1, Vec3.ZERO, 0);
        motion.advance(2, new Vec3(0, 0.4, 0), 15);

        var world = motion.sample(0.5f);
        var paperdoll = motion.sample(0.5f);
        assertTrue(world.offset().y < 0);
        assertTrue(world.turnAngle() > 0);
        assertEquals(world, paperdoll);
        world.offset().zero();
        assertEquals(paperdoll, motion.sample(0.5f));
        motion.advance(2, new Vec3(0, 0.4, 0), 15);
        assertEquals(paperdoll, motion.sample(0.5f));
    }

    @Test
    void teleportResetsBothSprings() {
        var motion = new CarryOnMotion();
        motion.advance(1, Vec3.ZERO, 0);
        motion.advance(2, new Vec3(0, 0.4, 0), 15);
        motion.advance(3, new Vec3(30, 0.4, 0), 80);
        assertEquals(new CarryOnMotion.Sample(new Vector3f(), 0), motion.sample(0.5f));
    }
}
