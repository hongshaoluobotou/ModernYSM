package rip.ysm.compat.carryon;

import com.elfmcys.yesstevemodel.client.animation.predicate.PlayerAnimationPredicate;
import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.BoneTransformProvider;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.CompositeAnimationController;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import com.elfmcys.yesstevemodel.geckolib3.geo.render.built.GeoModel;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;

import java.util.List;

import java.util.function.Consumer;

final class CarryOnAnimationController extends CompositeAnimationController<CustomPlayerEntity> {
    private final CustomPlayerEntity player;
    private AnimatedGeoModel gripModel;
    private IntOpenHashSet gripBones = new IntOpenHashSet();

    CarryOnAnimationController(CustomPlayerEntity player, String name) {
        super(player, name, 0.1f, new PlayerAnimationPredicate());
        this.player = player;
    }

    @Override
    public void forEachTransform(Consumer<BoneTransformProvider> consumer) {
        var model = player.getCurrentModel();
        if (model != gripModel) {
            gripModel = model;
            gripBones = new IntOpenHashSet();
            if (model != null) {
                var bones = model.getGeoModel().bakedBones;
                if (bones != null && (!addGripBranch(bones, gripBones, new CarryOnArm(model.leftHandBones(), "Left").upperBoneName())
                        || !addGripBranch(bones, gripBones, new CarryOnArm(model.rightHandBones(), "Right").upperBoneName()))) {
                    gripBones.clear();
                }
            }
        }
        if (!gripBones.isEmpty() && preservesLocomotion()) {
            // 跑跳时只叠加两条持握臂的子树；共用躯干、裙摆和腿仍由主动画驱动。
            super.forEachTransform(provider -> {
                if (gripBones.contains(provider.getBoneTarget().bone.getBoneId())) consumer.accept(provider);
            });
        } else super.forEachTransform(consumer);
    }

    private boolean preservesLocomotion() {
        return (matchesCurrentPredicateAnimation("carryon:entity") || matchesCurrentPredicateAnimation("carryon:block"))
                && player.getAnimationData().getAnimationControllerByName("player.main") instanceof CompositeAnimationController<?> main
                && (main.matchesCurrentPredicateAnimation("run") || main.matchesCurrentPredicateAnimation("jump"));
    }

    static boolean addGripBranch(List<GeoModel.BakedBone> bones, IntOpenHashSet ids, String armName) {
        if (armName == null) return false;
        boolean found = false;
        for (int i = 0; i < bones.size(); i++) {
            for (int j = i, remaining = bones.size(); j >= 0 && remaining-- > 0; j = bones.get(j).parentIdx) {
                if (armName.equals(bones.get(j).name)) {
                    ids.add(StringPool.computeIfAbsent(bones.get(i).name));
                    found = true;
                    break;
                }
            }
        }
        return found;
    }
}
