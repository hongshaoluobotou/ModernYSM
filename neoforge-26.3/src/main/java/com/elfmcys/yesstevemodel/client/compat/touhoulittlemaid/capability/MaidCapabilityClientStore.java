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
     * 必须自己监听实体卸载事件清理，否则长时间游戏会按 UUID 累积。
     * Fabric 端用 {@code ClientEntityEvents.ENTITY_UNLOAD}；NeoForge 对应 {@code EntityLeaveLevelEvent}，
     * 该事件双端都会触发，这里限定客户端 level 与 get() 的客户端判定保持一致。</p>
     */
    public static void registerEvents() {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent.class, event -> {
                    if (event.getLevel().isClientSide() && event.getEntity() instanceof EntityMaid maid) {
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
