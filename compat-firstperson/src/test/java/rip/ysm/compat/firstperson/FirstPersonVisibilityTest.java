package rip.ysm.compat.firstperson;

import com.elfmcys.yesstevemodel.client.renderer.PlayerBodyVisibility;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FirstPersonVisibilityTest {
    @Test
    void preservesSwimmingOffsetAndAddsOnlyModelHeightCorrection() {
        var offset = new Vec3(0.2, -0.375, 0.4);
        assertEquals(offset, FirstPersonCompat.adjustViewOffset(offset, 1.5f));
        assertEquals(new Vec3(0.2, 0.125, 0.4), FirstPersonCompat.adjustViewOffset(offset, 1.0f));
    }
    @Test
    void translatesSingleHandFlagsIntoPhysicalArmsOnlyForLeftHandedPlayers() {
        assertEquals(new PlayerBodyVisibility(true, false, false), FirstPersonCompat.normalizeBodyVisibility(HumanoidArm.LEFT, false, true, false));
        assertEquals(new PlayerBodyVisibility(false, true, false), FirstPersonCompat.normalizeBodyVisibility(HumanoidArm.LEFT, true, false, false));
        assertEquals(new PlayerBodyVisibility(false, true, false), FirstPersonCompat.normalizeBodyVisibility(HumanoidArm.RIGHT, false, true, false));
    }

    @Test
    void keepsTwoHandFlagsAndTorsoIndependent() {
        assertEquals(new PlayerBodyVisibility(true, true, true), FirstPersonCompat.normalizeBodyVisibility(HumanoidArm.LEFT, true, true, true));
        assertEquals(new PlayerBodyVisibility(false, false, true), FirstPersonCompat.normalizeBodyVisibility(HumanoidArm.LEFT, false, false, true));
    }
}
