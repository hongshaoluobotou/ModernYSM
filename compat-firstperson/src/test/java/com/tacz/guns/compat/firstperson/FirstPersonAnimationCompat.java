package com.tacz.guns.compat.firstperson;

import java.lang.reflect.Proxy;
import java.util.function.BooleanSupplier;

/** 测试替身：复刻 TACZ 动态代理的归属，不需要把游戏模组加入单测类路径。 */
public final class FirstPersonAnimationCompat {
    private FirstPersonAnimationCompat() {}

    public static BooleanSupplier createGuard() {
        return (BooleanSupplier) Proxy.newProxyInstance(FirstPersonAnimationCompat.class.getClassLoader(),
                new Class<?>[]{BooleanSupplier.class}, (proxy, method, args) -> true);
    }
}
