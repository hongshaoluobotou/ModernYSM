package com.elfmcys.yesstevemodel.client.compat.tacz;

import com.elfmcys.yesstevemodel.YesSteveModel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import rip.ysm.api.PlatformAPI;

import java.lang.reflect.Method;
import java.util.Optional;

/** 三条 26.3 移植线共享的公开接口；缓存方法，不把某个发行版变成硬依赖。 */
public final class TaczAccess {
    private static final class Holder {
        static final TaczAccess INSTANCE = load();
    }

    private final Class<?> gunClass;
    private final Class<?> operatorClass;
    private final Class<?> clientOperatorClass;
    private final Method gunId, fireMode, commonIndex, gunType;
    private final Method shoot, aim, reload, reloadTime, melee, draw, clientShoot;
    private boolean reportedFailure;
    private final java.util.Map<LivingEntity, Sample> samples = new com.google.common.collect.MapMaker().weakKeys().makeMap();

    private record Sample(int tick, State state) {
    }

    private TaczAccess() throws ReflectiveOperationException {
        gunClass = Class.forName("com.tacz.guns.api.item.IGun");
        operatorClass = Class.forName("com.tacz.guns.api.entity.IGunOperator");
        clientOperatorClass = Class.forName("com.tacz.guns.api.client.gameplay.IClientPlayerGunOperator");
        gunId = gunClass.getMethod("getGunId", ItemStack.class);
        fireMode = gunClass.getMethod("getFireMode", ItemStack.class);
        commonIndex = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", Identifier.class);
        gunType = Class.forName("com.tacz.guns.resource.index.CommonGunIndex").getMethod("getType");
        shoot = operatorClass.getMethod("getSynShootCoolDown");
        aim = operatorClass.getMethod("getSynAimingProgress");
        reload = operatorClass.getMethod("getSynReloadState");
        reloadTime = reload.getReturnType().getMethod("getCountDown");
        melee = operatorClass.getMethod("getSynMeleeCoolDown");
        draw = operatorClass.getMethod("getSynDrawCoolDown");
        clientShoot = clientOperatorClass.getMethod("getClientShootCoolDown");
    }

    private static TaczAccess load() {
        if (!PlatformAPI.isModLoaded("tacz")) return null;
        try {
            TaczAccess access = new TaczAccess();
            YesSteveModel.LOGGER.info("[YSM] TACZ 兼容接口已启用，版本 {}，加载器 {}",
                    PlatformAPI.getModVersion("tacz"), PlatformAPI.getPlatformName());
            return access;
        } catch (ReflectiveOperationException | LinkageError e) {
            YesSteveModel.LOGGER.error("[YSM] 无法加载 TACZ 兼容接口，保留中性动画绑定", e);
            return null;
        }
    }

    public static TaczAccess get() {
        return Holder.INSTANCE;
    }

    public boolean isGun(ItemStack stack) {
        return !stack.isEmpty() && gunClass.isInstance(stack.getItem());
    }

    // 可选接口独立解析，旧发行线缺失时不能关闭整个 TACZ 兼容。
    private static final class KeptItemHolder {
        static final Method GET = find();

        private static Method find() {
            try {
                return Class.forName("com.tacz.guns.api.client.other.KeepingItemRenderer")
                        .getMethod("getCurrentRenderItem");
            } catch (ReflectiveOperationException | LinkageError e) {
                return null;
            }
        }
    }

    /** 与 TACZ 的收枪过渡一致：暂存物品优先，结束后回到真实主手。 */
    public boolean isRenderingMainHandGun(ItemStack mainHand) {
        Method getter = KeptItemHolder.GET;
        Object kept = getter == null ? null : call(getter, null);
        return isGun(kept instanceof ItemStack stack && !stack.isEmpty() ? stack : mainHand);
    }

    private Object call(Method method, Object target, Object... args) {
        try {
            return method.invoke(target, args);
        } catch (ReflectiveOperationException | RuntimeException e) {
            if (!reportedFailure) {
                reportedFailure = true;
                YesSteveModel.LOGGER.error("[YSM] TACZ 接口调用失败：{}", method, e);
            }
            return null;
        }
    }

    public Identifier gunId(ItemStack stack) {
        return isGun(stack) ? (Identifier) call(gunId, stack.getItem(), stack) : null;
    }

    public String gunType(ItemStack stack) {
        Identifier id = gunId(stack);
        if (id == null) return "";
        Object value = call(commonIndex, null, id);
        if (!(value instanceof Optional<?> index) || index.isEmpty()) return "";
        Object type = call(gunType, index.get());
        return type instanceof String text ? text : "";
    }

    public String fireMode(ItemStack stack) {
        Object mode = isGun(stack) ? call(fireMode, stack.getItem(), stack) : null;
        return mode instanceof Enum<?> value && !value.name().equals("UNKNOWN") ? value.name() : "";
    }

    private double number(Method method, LivingEntity entity) {
        Object result = operatorClass.isInstance(entity) ? call(method, entity) : null;
        return result instanceof Number value ? value.doubleValue() : 0;
    }

    public State state(LivingEntity entity) {
        Sample sample = samples.get(entity);
        if (sample != null && sample.tick() == entity.tickCount) return sample.state();
        double shootTime = number(shoot, entity);
        if (clientOperatorClass.isInstance(entity)) {
            Object local = call(clientShoot, entity);
            if (local instanceof Number value) shootTime = Math.max(shootTime, value.doubleValue());
        }
        Object reloadState = operatorClass.isInstance(entity) ? call(reload, entity) : null;
        Object remaining = reloadState == null ? null : call(reloadTime, reloadState);
        State state = new State(shootTime, number(aim, entity),
                remaining instanceof Number value ? value.doubleValue() : 0,
                number(melee, entity), number(draw, entity));
        samples.put(entity, new Sample(entity.tickCount, state));
        return state;
    }

    public record State(double shoot, double aim, double reload, double melee, double draw) {
    }
}
