package com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid;

import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.event.MaidClientTickEvent;
import com.elfmcys.yesstevemodel.client.compat.touhoulittlemaid.event.MaidScreenEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.event.OpenYsmMaidScreenEvent;
import com.github.tartaricacid.touhoulittlemaid.compat.ysm.event.YsmMaidClientTickEvent;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntityChair;
import com.github.tartaricacid.touhoulittlemaid.entity.item.EntitySit;
import com.github.tartaricacid.touhoulittlemaid.entity.passive.EntityMaid;
import com.github.tartaricacid.touhoulittlemaid.item.ItemGohei;
import com.github.tartaricacid.touhoulittlemaid.platform.Platform;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

public class MaidEventHandler {

    public static void init() {
        // 屏幕/tick 事件只在客户端有意义，专用服务器无需注册。
        if (rip.ysm.api.PlatformAPI.isServer()) {
            return;
        }
        Platform.get().registerEvent(OpenYsmMaidScreenEvent.class, new MaidScreenEvent()::onOpenMaidScreen);
        Platform.get().registerEvent(YsmMaidClientTickEvent.class, new MaidClientTickEvent()::onMaidClientTick);
        // 右键方块写 NBT 属双端共用逻辑，已移至 MaidInteractionEvent#register()，
        // 由 TouhouMaidCompat.init() 经 CommonEvent.register() 双端路径注册。
    }

    public static boolean isMaid(Entity entity) {
        return entity instanceof EntityMaid;
    }

    public static boolean isYsmModelMaid(Entity entity) {
        if (!(entity instanceof EntityMaid entityMaid)) {
            return false;
        }
        return entityMaid.isYsmModel();
    }

    public static boolean isChair(Entity entity) {
        return entity instanceof EntityChair;
    }

    public static boolean isSit(Entity entity) {
        return entity instanceof EntitySit;
    }

    public static String getChairModelId(Entity entity) {
        if (entity instanceof EntityChair) {
            return ((EntityChair) entity).getModelId();
        }
        return StringPool.EMPTY;
    }

    public static boolean isMaidFishing(LivingEntity livingEntity) {
        return (livingEntity instanceof EntityMaid) && ((EntityMaid) livingEntity).fishing != null;
    }

    public static boolean isGohei(Item item) {
        return item instanceof ItemGohei;
    }
}
