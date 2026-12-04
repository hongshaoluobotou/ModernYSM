package rip.ysm.compat.touhoulittlemaid.fabric;

import com.elfmcys.yesstevemodel.network.message.FeedbackData;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;

public final class TouhouMaidCompatImpl {

    private TouhouMaidCompatImpl() {
    }

    public static boolean isLoaded() {
        return com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.isLoaded();
    }

    public static void init() {
        com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.init();
    }

    public static boolean isMaidEntity(Entity entity) {
        return com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.isMaidEntity(entity);
    }

    public static void handleProjectileOwner(Projectile projectile, Entity entity) {
        com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.handleProjectileOwner(projectile, entity);
    }

    public static void registerAnimationRoulette(Entity entity, String str, int i) {
        com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.registerAnimationRoulette(entity, str, i);
    }

    public static void applyFeedback(Entity entity, FeedbackData message) {
        com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.applyFeedback(entity, message);
    }

    @Environment(EnvType.CLIENT)
    public static void playMaidAnimation(Entity entity, String str) {
        com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.TouhouMaidCompat.playMaidAnimation(entity, str);
    }
}
