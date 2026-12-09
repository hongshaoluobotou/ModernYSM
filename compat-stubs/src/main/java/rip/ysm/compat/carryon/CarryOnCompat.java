package rip.ysm.compat.carryon;

// 未启用联动的目标仍提供中性查询；真实现在 compat-carryon 源码集。

import com.elfmcys.yesstevemodel.client.animation.molang.CtrlBinding;
import com.elfmcys.yesstevemodel.client.entity.CustomPlayerEntity;
import com.elfmcys.yesstevemodel.geckolib3.core.controller.IAnimationController;
import net.minecraft.world.entity.player.Player;

import java.util.Optional;
import java.util.function.BiFunction;

public final class CarryOnCompat {

    private CarryOnCompat() {
    }

    public static void init() {
    }

    
    public static boolean isLoaded() {
        return false;
    }

    
    public static Optional<BiFunction<String, CustomPlayerEntity, IAnimationController<CustomPlayerEntity>>> getControllerFactory() {
        return Optional.empty();
    }

    
    public static boolean isCarriedByPlayer(Player player) {
        return false;
    }

    
    public static void registerBindings(CtrlBinding binding) {
        binding.livingEntityVar("carryon_type", ctx -> com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool.EMPTY);
        binding.livingEntityVar("carryon_is_princess", ctx -> false);
    }
}
