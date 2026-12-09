package rip.ysm.compat.carryon;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import tschipp.carryon.common.carry.CarryOnData;
import tschipp.carryon.common.carry.CarryOnDataManager;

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
        return CarryOnCompat.isLoaded() && livingEntity.getVehicle() instanceof Player carrier
                && getCarryType(carrier) == CarryType.PLAYER;
    }

    public static CarryType getCarryType(Player player) {
        if (!CarryOnCompat.isLoaded()) return CarryType.NONE;
        try {
            return Api.getCarryType(player);
        } catch (RuntimeException e) {
            CarryOnRenderErrors.Stage.QUERY.warn(e);
            return CarryType.NONE;
        }
    }

    // 只有装了 Carry On 的客户端才链接它的类。
    private static final class Api {
        private static CarryType getCarryType(Player player) {
            CarryOnData data = CarryOnDataManager.getCarryData(player);
            return switch (data.getType()) {
                case BLOCK -> CarryType.BLOCK;
                case ENTITY -> CarryType.ENTITY;
                case PLAYER -> CarryType.PLAYER;
                case INVALID -> CarryType.NONE;
            };
        }
    }
}
