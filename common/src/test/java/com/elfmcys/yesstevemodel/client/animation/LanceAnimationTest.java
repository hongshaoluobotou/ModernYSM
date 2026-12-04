package com.elfmcys.yesstevemodel.client.animation;

import com.elfmcys.yesstevemodel.client.animation.condition.InnerClassify;
import com.elfmcys.yesstevemodel.util.EquipmentUtil;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentInitializers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class LanceAnimationTest {
    private static final String DEFAULT_MODEL = "/assets/yes_steve_model/builtin/default/";

    @BeforeAll
    static void bootstrapMinecraft() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.DATA_COMPONENT_INITIALIZERS.build(VanillaRegistries.createWorldLookup())
                .forEach(DataComponentInitializers.PendingComponents::apply);
    }

    @Test
    void vanillaSpearAndTridentHaveDifferentModelAnimationKeys() {
        assertEquals("lance", InnerClassify.getItemType(new ItemStack(Items.IRON_SPEAR)));
        assertEquals("spear", InnerClassify.getItemType(new ItemStack(Items.TRIDENT)));
        assertTrue(EquipmentUtil.getItemUseAnimationByName("spear").isEmpty());
        assertEquals(ItemUseAnimation.SPEAR, EquipmentUtil.getItemUseAnimationByName("lance").orElseThrow());
        assertEquals("lance", EquipmentUtil.getItemUseAnimationName(ItemUseAnimation.SPEAR));
        assertEquals("bow", EquipmentUtil.getItemUseAnimationName(ItemUseAnimation.BOW));
    }

    @Test
    void defaultModelReferencesOfficialLanceAnimations() throws IOException {
        var bundle = readJson("ysm.json");
        String armPath = bundle.getAsJsonObject("files").getAsJsonObject("player")
                .getAsJsonObject("animation").get("arm").getAsString();
        var animations = readJson(armPath).getAsJsonObject("animations");
        for (String name : List.of("hold_mainhand:lance", "hold_offhand:lance", "swing:lance",
                "use_mainhand:lance", "use_offhand:lance", "hold_mainhand:spear")) {
            assertTrue(animations.has(name), name);
            assertFalse(animations.getAsJsonObject(name).getAsJsonObject("bones").isEmpty(), name);
        }
    }

    private static JsonObject readJson(String path) throws IOException {
        try (var stream = LanceAnimationTest.class.getResourceAsStream(DEFAULT_MODEL + path)) {
            assertNotNull(stream, path);
            try (var reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }
}
