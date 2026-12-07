package com.elfmcys.yesstevemodel.client.renderer.layer;

import com.elfmcys.yesstevemodel.config.ConfigSpec;
import com.elfmcys.yesstevemodel.config.GeneralConfig;
import com.elfmcys.yesstevemodel.config.GeneralConfig.VanillaElytraMode;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoBone;
import com.mojang.blaze3d.vertex.PoseStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ElytraLocatorTest {
    private static AnimatedGeoBone bone(String name, float y, float z) {
        return new AnimatedGeoBone(new GeoBone(name, false, false, false, 0, y, z, 0, 0, 0), new float[12], 0, new float[16], 0);
    }

    @Test
    void matchesOfficialSteveAnchor() {
        var root = bone("Root", 0, 0);
        var locator = bone("ElytraLocator", 23, 2);
        var chain = List.of(root, locator);
        PoseStack pose = new PoseStack();
        assertTrue(CustomPlayerElytraLayer.applyWingPose(pose, chain, VanillaElytraMode.AUTO));
        assertEquals(1.4375f, pose.last().pose().m31(), 0.00001f);
        assertEquals(0.125f, pose.last().pose().m32(), 0.00001f);
        assertEquals(-1.0f, pose.last().pose().m11(), 0.00001f);
    }

    @Test
    void rejectsMissingAndCollapsedAncestorButAppliesTerminalScale() {
        var root = bone("Root", 0, 0);
        var locator = bone("ElytraLocator", 23, 2);
        var chain = List.of(root, locator);
        assertFalse(CustomPlayerElytraLayer.applyWingPose(new PoseStack(), List.of(), VanillaElytraMode.AUTO));
        root.setScaleX(0);
        root.setScaleY(0);
        root.setScaleZ(0);
        assertFalse(CustomPlayerElytraLayer.applyWingPose(new PoseStack(), chain, VanillaElytraMode.AUTO));

        root.setScaleX(1);
        locator.setScaleX(0);
        locator.setScaleY(0);
        locator.setScaleZ(0);
        var pose = new PoseStack();
        assertTrue(CustomPlayerElytraLayer.applyWingPose(pose, chain, VanillaElytraMode.AUTO));
        assertEquals(0.0f, pose.last().pose().m00(), 0.00001f);
    }

    @Test
    void animatedAncestorRotatesTheAnchorAndWingTogether() {
        var parent = bone("Parent", 16, 0);
        parent.setRotationX((float) Math.PI / 2);
        var locator = bone("ElytraLocator", 32, 0);
        var pose = new PoseStack();
        assertTrue(CustomPlayerElytraLayer.applyWingPose(pose, List.of(parent, locator), VanillaElytraMode.AUTO));
        assertEquals(1.0f, pose.last().pose().m31(), 0.00001f);
        assertEquals(1.0f, pose.last().pose().m32(), 0.00001f);
        assertEquals(-1.0f, pose.last().pose().m12(), 0.00001f);
    }

    @Test
    void onlyAlexAndStevePassTheRestrictedMode() {
        assertTrue(CustomPlayerElytraLayer.allowsModel(VanillaElytraMode.ALEX_STEVE, "misc/1_alex"));
        assertTrue(CustomPlayerElytraLayer.allowsModel(VanillaElytraMode.ALEX_STEVE, "misc/2_steve"));
        assertFalse(CustomPlayerElytraLayer.allowsModel(VanillaElytraMode.ALEX_STEVE, "default"));
        assertFalse(CustomPlayerElytraLayer.allowsModel(VanillaElytraMode.OFF, "misc/2_steve"));
        assertTrue(CustomPlayerElytraLayer.allowsModel(VanillaElytraMode.AUTO, "custom/example"));
        assertTrue(CustomPlayerElytraLayer.allowsModel(VanillaElytraMode.ALL, "custom/example"));
    }

    @Test
    void allModelsUsesVanillaBackPositionWhenLocatorIsMissingOrCollapsed() {
        var locator = bone("ElytraLocator", 23, 2);
        assertTrue(CustomPlayerElytraLayer.applyWingPose(new PoseStack(), List.of(locator), VanillaElytraMode.ALL));
        locator.setScaleX(0);
        locator.setScaleY(0);
        locator.setScaleZ(0);
        for (var chain : List.of(List.<AnimatedGeoBone>of(), List.of(locator))) {
            var pose = new PoseStack();
            assertTrue(CustomPlayerElytraLayer.applyWingPose(pose, chain, VanillaElytraMode.ALL));
            assertEquals(1.501f, pose.last().pose().m31(), 0.00001f);
            assertEquals(0.125f, pose.last().pose().m32(), 0.00001f);
            assertEquals(-1.0f, pose.last().pose().m11(), 0.00001f);
        }
    }

    @Test
    void defaultsToAlexSteveAndMigratesLegacyBooleans(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("client.toml");
        for (String oldValue : List.of("", "true", "false", "\"ALL\"")) {
            Files.writeString(file, oldValue.isEmpty() ? "" : "[general]\nShowVanillaElytra = " + oldValue + "\n");
            var builder = ConfigSpec.builder(file);
            GeneralConfig.defineGeneral(builder);
            builder.build();
            var expected = switch (oldValue) {
                case "false" -> VanillaElytraMode.OFF;
                case "true" -> VanillaElytraMode.AUTO;
                case "\"ALL\"" -> VanillaElytraMode.ALL;
                default -> VanillaElytraMode.ALEX_STEVE;
            };
            assertEquals(expected, GeneralConfig.SHOW_VANILLA_ELYTRA.get());
            assertTrue(Files.readString(file).contains("\"" + expected.name() + "\""));
        }
    }
}
