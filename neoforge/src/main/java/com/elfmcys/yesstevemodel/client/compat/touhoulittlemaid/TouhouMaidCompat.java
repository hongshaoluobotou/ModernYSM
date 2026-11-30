package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.event.MaidInteractionEvent;
import com.elfmcys.yesstevemodel.network.message.FeedbackData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;

public class TouhouMaidCompat {

    private static final String MOD_ID = "touhou_little_maid";

    public static boolean isLoaded() {
        // 必须用 YSM 自己的平台抽象判定：TLM 的 Platform.get() 在 TLM 未安装时
        // ServiceLoader 找不到实现会抛异常，不能用于软依赖探测。
        return rip.ysm.api.PlatformAPI.isModLoaded(MOD_ID);
    }

    public static void init() {
        // 双端路径（CommonEvent.register）：右键方块写 NBT 的逻辑在服务端也要生效。
        if (isLoaded()) {
            MaidInteractionEvent.register();
        }
    }

    public static boolean isMaidEntity(Entity entity) {
        if (isLoaded()) {
            return TouhouMaidModelHandler.isMaidEntity(entity);
        }
        return false;
    }

    public static void handleProjectileOwner(Projectile projectile, Entity entity) {
        if (isLoaded()) {
            TouhouMaidModelHandler.applyProjectileModelFromMaid(projectile, entity);
        }
    }

    public static void registerAnimationRoulette(Entity entity, String str, int i) {
        if (isLoaded()) {
            TouhouMaidModelHandler.activateRouletteAnimation(entity, str, i);
        }
    }

    public static void applyFeedback(Entity entity, FeedbackData message) {
        if (isLoaded()) {
            TouhouMaidModelHandler.handleMaidFeedback(entity, message);
        }
    }

    public static void playMaidAnimation(Entity entity, String str) {
        if (isLoaded()) {
            TouhouMaidModelHandler.executeMaidMolang(entity, str);
        }
    }
}
