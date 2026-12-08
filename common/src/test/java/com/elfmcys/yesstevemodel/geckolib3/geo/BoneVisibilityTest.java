package com.elfmcys.yesstevemodel.geckolib3.geo;

import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel;
import com.elfmcys.yesstevemodel.resource.models.GeometryDescription;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BoneVisibilityTest {
    @Test
    void distinguishesSelfHiddenSubtreeHiddenAndZeroScale() {
        assertEquals(12, vertices(false, false, 1));
        assertEquals(8, vertices(true, false, 1));
        assertEquals(8, vertices(false, true, 1));
        assertEquals(4, vertices(true, true, 1));
        assertEquals(4, vertices(false, false, 0));
        assertEquals(12, vertices(false, false, 1));
    }

    private int vertices(boolean hideSelf, boolean hideChildren, float rootScale) {
        String[][] locators = new String[35][];
        Arrays.setAll(locators, i -> new String[0]);
        var geometry = new GeometryDescription("test", 16, 16, 1, 1, new double[3]);
        var mesh = new GeoModel(new GeoBone[0], locators, new boolean[3], geometry, new boolean[1]);
        mesh.bakedBones = List.of(bone(-1), bone(0), bone(-1));
        float[] params = new float[36];
        for (int i = 0; i < 3; i++) Arrays.fill(params, i * 12 + 6, i * 12 + 9, i == 0 ? rootScale : 1);
        params[9] = hideSelf ? 1 : 0;
        params[10] = hideChildren ? 1 : 0;
        var count = new AtomicInteger();
        VertexConsumer sink = (VertexConsumer) Proxy.newProxyInstance(VertexConsumer.class.getClassLoader(),
                new Class<?>[]{VertexConsumer.class}, (proxy, method, args) -> {
                    if (method.getName().equals("addVertex")) count.incrementAndGet();
                    return method.getReturnType() == void.class ? null : proxy;
                });
        NativeModelRenderer.renderMesh(sink, new PoseStack().last(), mesh, params, null, 0, 0, 0, 0, 1, 1, 1, 1);
        return count.get();
    }

    private static GeoModel.BakedBone bone(int parent) {
        var bone = new GeoModel.BakedBone();
        bone.parentIdx = parent;
        var cube = new GeoModel.BakedCube();
        cube.quads.add(new GeoModel.BakedQuad());
        bone.cubes.add(cube);
        return bone;
    }
}
