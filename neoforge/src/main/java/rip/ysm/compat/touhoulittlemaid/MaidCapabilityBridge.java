package rip.ysm.compat.touhoulittlemaid;

import net.minecraft.world.entity.Entity;
import rip.ysm.compat.touhoulittlemaid.neoforge.MaidCapabilityBridgeImpl;

import java.util.Optional;

/**
 * 按实体取 YSM 的动画能力对象（Fabric 真实现，客户端 UUID 缓存）。
 */
public final class MaidCapabilityBridge {

    private MaidCapabilityBridge() {
    }

    public static Optional<Object> get(Entity entity) {
        return MaidCapabilityBridgeImpl.get(entity);
    }
}
