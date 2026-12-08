package rip.ysm.compat.firstperson;

import com.tacz.guns.compat.firstperson.FirstPersonAnimationCompat;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FirstPersonTacCompatTest {
    @Test
    void exemptsTaczGuardOnlyInWorldBodyScope() {
        var tacz = FirstPersonAnimationCompat.createGuard();
        assertTrue(FirstPersonTacCompat.permitsBodyDespiteGuard(true, tacz));
        assertFalse(FirstPersonTacCompat.permitsBodyDespiteGuard(false, tacz));
    }

    @Test
    void preservesOtherVetoesEvenWithIdenticalProxyLabel() {
        var other = Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[]{BooleanSupplier.class},
                (proxy, method, args) -> method.getName().equals("toString") ? "TACZ first-person viewmodel guard" : true);
        assertFalse(FirstPersonTacCompat.permitsBodyDespiteGuard(true, other));
        assertFalse(FirstPersonTacCompat.permitsBodyDespiteGuard(true, (BooleanSupplier) () -> true));
    }
}
