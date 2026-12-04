package rip.ysm.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.network.message.FeedbackData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import rip.ysm.compat.touhoulittlemaid.neoforge.TouhouMaidCompatImpl;

/**
 * Touhou Little Maid 通用（双端）联动门面（Fabric 真实现）。
 */
public final class TouhouMaidCompat {

    private TouhouMaidCompat() {
    }

    public static boolean isLoaded() {
        return TouhouMaidCompatImpl.isLoaded();
    }

    public static void init() {
        TouhouMaidCompatImpl.init();
    }

    public static boolean isMaidEntity(Entity entity) {
        return TouhouMaidCompatImpl.isMaidEntity(entity);
    }

    public static void handleProjectileOwner(Projectile projectile, Entity entity) {
        TouhouMaidCompatImpl.handleProjectileOwner(projectile, entity);
    }

    public static void registerAnimationRoulette(Entity entity, String str, int i) {
        TouhouMaidCompatImpl.registerAnimationRoulette(entity, str, i);
    }

    public static void applyFeedback(Entity entity, FeedbackData message) {
        TouhouMaidCompatImpl.applyFeedback(entity, message);
    }

    public static void playMaidAnimation(Entity entity, String str) {
        TouhouMaidCompatImpl.playMaidAnimation(entity, str);
    }
}
