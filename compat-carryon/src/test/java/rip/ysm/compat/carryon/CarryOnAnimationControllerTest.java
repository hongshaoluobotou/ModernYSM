package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CarryOnAnimationControllerTest {
    @Test
    void masksByGripBranchRatherThanModelOrBodyBoneNames() {
        var trunk = bone("trunk", -1);
        var accessory = bone("cape", 0);
        var arm = bone("gripBranch", 0);
        var hand = bone("palm", 2);
        var sleeve = bone("sleeve", 2);
        var ids = new IntOpenHashSet();
        assertTrue(CarryOnAnimationController.addGripBranch(List.of(trunk, accessory, arm, hand, sleeve), ids, arm.name));
        assertEquals(IntOpenHashSet.of(StringPool.computeIfAbsent(arm.name),
                StringPool.computeIfAbsent(hand.name), StringPool.computeIfAbsent(sleeve.name)), ids);
    }

    private static GeoModel.BakedBone bone(String name, int parent) {
        var bone = new GeoModel.BakedBone();
        bone.name = name;
        bone.parentIdx = parent;
        return bone;
    }
}
