package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.capability;

import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

public final class MaidCapabilityClientStore {

    private static final ConcurrentMap<UUID, MaidCapability> STORE = new ConcurrentHashMap<>();

    private MaidCapabilityClientStore() {
    }

    public static Optional<MaidCapability> get(EntityMaid maid) {
        if (!maid.level().isClientSide()) {
            return Optional.empty();
        }
        return Optional.of(STORE.computeIfAbsent(maid.getUUID(), u -> new MaidCapability(maid, true)));
    }

    /**
     * 注册客户端实体卸载时的清理回调。
     *
     * <p>1.20.1 用 Forge capability（挂在实体上，实体释放即回收）；26.3 改成 UUID 键的静态表，
     * 必须自己监听 {@code ClientEntityEvents.ENTITY_UNLOAD} 清理，否则长时间游戏会按 UUID 累积。</p>
     */
    public static void registerEvents() {
        net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
            if (entity instanceof EntityMaid maid) {
                remove(maid);
            }
        });
    }

    public static void remove(EntityMaid maid) {
        STORE.remove(maid.getUUID());
    }

    public static void clear() {
        STORE.clear();
    }
}
