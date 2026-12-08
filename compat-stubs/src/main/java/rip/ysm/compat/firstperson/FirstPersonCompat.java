package rip.ysm.compat.firstperson;

import com.elfmcys.yesstevemodel.client.renderer.PlayerBodyVisibility;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** 未启用 First-person Model 联动的构建目标使用中性实现。 */
public final class FirstPersonCompat {

    private FirstPersonCompat() {
    }

    public static void init() {
    }

    public static boolean isLoaded() {
        return false;
    }

    public static boolean isFirstPersonActive() {
        return false;
    }

    public static boolean shouldHideHead() {
        return false;
    }

    public static boolean shouldSuppressHandBackground(float viewPitch) {
        return false;
    }

    public static boolean isFirstPersonBodyState(AvatarRenderState state) {
        return false;
    }

    public static PlayerBodyVisibility bodyVisibility(AvatarRenderState state) {
        return PlayerBodyVisibility.VISIBLE;
    }

    public static void setViewAnchorHeightPixels(float height) {
    }
}
