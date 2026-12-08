package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.geckolib3.core.processor.IBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel.BakedBone;
import net.minecraft.world.entity.HumanoidArm;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** 本次身体提交的可见性，手部和持物层共用同一套物理左右侧。 */
public record PlayerBodyVisibility(boolean hideLeftArm, boolean hideRightArm, boolean hideTorso) {
    public static final PlayerBodyVisibility VISIBLE = new PlayerBodyVisibility(false, false, false);

    public boolean hidesArm(HumanoidArm arm) {
        return arm == HumanoidArm.LEFT ? hideLeftArm : hideRightArm;
    }

    public @Nullable Runnable applyTo(AnimatedGeoModel model) {
        if (equals(VISIBLE)) return null;
        var restore = new ArrayList<Runnable>();
        boolean prepared = false;
        try {
            if (hideLeftArm) hide(model.bones().get(StringPool.computeIfAbsent("LeftArm")), true, restore);
            if (hideRightArm) hide(model.bones().get(StringPool.computeIfAbsent("RightArm")), true, restore);
            if (hideTorso) {
                var bones = model.getGeoModel().bakedBones;
                for (int i = 0; i < bones.size(); i++) {
                    var bone = bones.get(i);
                    // 躯干常是手脚的祖先，只隐藏几何，不隐藏整个子树或改变挂点变换。
                    if (!bone.cubes.isEmpty() && isTorso(bones, i)) {
                        hide(model.bones().get(StringPool.computeIfAbsent(bone.name)), false, restore);
                    }
                }
            }
            prepared = true;
            return restore.isEmpty() ? null : () -> restore(restore);
        } finally {
            if (!prepared) restore(restore);
        }
    }

    static boolean isTorso(List<BakedBone> bones, int index) {
        boolean torso = false;
        for (int i = index, remaining = bones.size(); i >= 0 && remaining-- > 0; i = bones.get(i).parentIdx) {
            switch (bones.get(i).name) {
                case "Arm", "LeftArm", "RightArm", "Leg", "LeftLeg", "RightLeg", "DownBody", "Head", "AllHead", "Background" -> { return false; }
                case "UpBody", "UpperBody", "UpBody2", "UpperBody2", "Body", "Torso" -> torso = true;
                default -> { }
            }
        }
        return torso;
    }

    private static void hide(@Nullable IBone bone, boolean subtree, List<Runnable> restorations) {
        if (bone == null) return;
        boolean hidden = bone.isHidden();
        boolean childrenHidden = bone.childBonesAreHiddenToo();
        restorations.add(() -> bone.setHidden(hidden, childrenHidden));
        bone.setHidden(true, subtree || childrenHidden);
    }

    private static void restore(List<Runnable> restorations) {
        for (int i = restorations.size() - 1; i >= 0; i--) restorations.get(i).run();
    }
}
