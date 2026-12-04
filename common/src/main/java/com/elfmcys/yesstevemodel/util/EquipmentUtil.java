package com.elfmcys.yesstevemodel.util;

import it.unimi.dsi.fastutil.objects.Object2ReferenceOpenHashMap;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemUseAnimation;
import org.apache.commons.lang3.EnumUtils;

import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class EquipmentUtil {

    private static final Object2ReferenceOpenHashMap<String, EquipmentSlot> SLOT_BY_NAME = new Object2ReferenceOpenHashMap<>((Map) Arrays.stream(EquipmentSlot.values()).collect(Collectors.toMap(equipmentSlot -> equipmentSlot.getName().toLowerCase(Locale.US), equipmentSlot2 -> equipmentSlot2)));

    public static Optional<ItemUseAnimation> getItemUseAnimationByName(String str) {
        if ("spear".equalsIgnoreCase(str)) {
            // 旧模型的 spear 仅由物品分类匹配，不能回退到原版长矛的 SPEAR 枚举。
            return Optional.empty();
        }
        if ("lance".equalsIgnoreCase(str)) {
            return Optional.of(ItemUseAnimation.SPEAR);
        }
        return Optional.ofNullable(EnumUtils.getEnum(ItemUseAnimation.class, str.toUpperCase(Locale.US)));
    }

    public static String getItemUseAnimationName(ItemUseAnimation animation) {
        return animation == ItemUseAnimation.SPEAR ? "lance" : animation.name().toLowerCase(Locale.US);
    }

    public static Optional<EquipmentSlot> getEquipmentSlotByName(String str) {
        return Optional.ofNullable(SLOT_BY_NAME.get(str));
    }
}
