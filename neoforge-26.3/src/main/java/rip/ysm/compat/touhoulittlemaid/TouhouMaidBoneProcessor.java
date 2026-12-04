package rip.ysm.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoBone;
import com.elfmcys.yesstevemodel.geckolib3.geo.animated.AnimatedGeoModel;
import rip.ysm.compat.touhoulittlemaid.neoforge.TouhouMaidBoneProcessorImpl;

/**
 * 把 YSM 的骨骼/模型适配成 TLM 的 {@code ILocationBone} / {@code ILocationModel}（Fabric 真实现）。
 */
public final class TouhouMaidBoneProcessor {

    private TouhouMaidBoneProcessor() {
    }

    public static Object createLocationBone(AnimatedGeoBone bone) {
        return TouhouMaidBoneProcessorImpl.createLocationBone(bone);
    }

    public static Object createLocationModel(AnimatedGeoModel model) {
        return TouhouMaidBoneProcessorImpl.createLocationModel(model);
    }
}
