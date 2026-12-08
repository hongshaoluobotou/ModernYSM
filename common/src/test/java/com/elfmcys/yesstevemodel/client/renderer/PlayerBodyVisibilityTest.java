package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel;
import com.elfmcys.yesstevemodel.resource.models.GeometryDescription;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlayerBodyVisibilityTest {
    @Test
    void restoresAuthoredSelfAndChildFlagsAfterTheBodyPass() {
        var model = model(bone("LeftArm", -1));
        var arm = model.bones().get(StringPool.computeIfAbsent("LeftArm"));
        arm.setHidden(true, false);
        Runnable restore = new PlayerBodyVisibility(true, false, false).applyTo(model);
        assertTrue(arm.isHidden());
        assertTrue(arm.childBonesAreHiddenToo());
        restore.run();
        assertTrue(arm.isHidden());
        assertFalse(arm.childBonesAreHiddenToo());
    }

    @Test
    void hidesTorsoGeometryWithoutHidingLimbSubtreesAndRestoresIt() {
        var model = model(bone("UpBody", -1), bone("Jacket", 0), bone("RightArm", 0),
                bone("Sleeve", 2), bone("LeftLeg", 0), bone("UpperBody2", -1), bone("Body", 5));
        Runnable restore = new PlayerBodyVisibility(false, false, true).applyTo(model);
        for (String name : List.of("UpBody", "Jacket", "UpperBody2", "Body")) {
            var bone = model.bones().get(StringPool.computeIfAbsent(name));
            assertTrue(bone.isHidden(), name);
            assertFalse(bone.childBonesAreHiddenToo(), name);
        }
        for (String name : List.of("RightArm", "Sleeve", "LeftLeg")) {
            assertFalse(model.bones().get(StringPool.computeIfAbsent(name)).isHidden(), name);
        }
        restore.run();
        assertTrue(model.bones().values().stream().noneMatch(b -> b.isHidden()));
    }

    private static GeoModel.BakedBone bone(String name, int parent) {
        var bone = new GeoModel.BakedBone();
        bone.name = name;
        bone.parentIdx = parent;
        bone.cubes.add(new GeoModel.BakedCube());
        return bone;
    }

    private static AnimatedGeoModel model(GeoModel.BakedBone... bones) {
        var locators = new String[35][];
        Arrays.setAll(locators, i -> new String[0]);
        var geo = new GeoModel(Arrays.stream(bones)
                .map(b -> new GeoBone(b.name, false, false, false, 0, 0, 0, 0, 0, 0)).toArray(GeoBone[]::new),
                locators, new boolean[3], new GeometryDescription("test", 16, 16, 1, 1, new double[3]), new boolean[1]);
        geo.bakedBones = List.of(bones);
        return new AnimatedGeoModel(geo);
    }
}
