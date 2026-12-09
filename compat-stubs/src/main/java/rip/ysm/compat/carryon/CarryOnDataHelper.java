package rip.ysm.compat.carryon;

// 未启用联动的目标使用中性查询；真实现在 compat-carryon 源码集。

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class CarryOnDataHelper {

    public enum CarryType {
        ENTITY,
        BLOCK,
        PLAYER,
        NONE
    }

    private CarryOnDataHelper() {
    }

    public static boolean isCarriedByPlayer(LivingEntity livingEntity) {
        return false;
    }

    public static CarryType getCarryType(Player player) {
        return CarryType.NONE;
    }
}
