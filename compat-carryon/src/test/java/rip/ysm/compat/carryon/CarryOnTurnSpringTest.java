package rip.ysm.compat.carryon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CarryOnTurnSpringTest {
    @Test
    void lagsInBothDirectionsAndInterpolates() {
        var spring = new CarryOnTurnSpring();
        spring.step(0, 20);
        float right = spring.sample(1);
        assertTrue(right > 0 && right < 20);
        assertEquals(right / 2, spring.sample(0.5f), 0.001f);

        spring.reset();
        spring.step(0, -20);
        assertEquals(-right, spring.sample(1), 0.001f);
    }

    @Test
    void wrapsYawAndSettlesWithARebound() {
        var spring = new CarryOnTurnSpring();
        spring.step(179, -179);
        assertTrue(spring.sample(1) > 0 && spring.sample(1) < 2);

        boolean rebounded = false;
        for (int i = 0; i < 30; i++) {
            spring.step(-179, -179);
            rebounded |= spring.sample(1) < 0;
        }
        assertTrue(rebounded);
        assertEquals(0, spring.sample(1), 0.02f);
    }

    @Test
    void clampsSharpTurnsAndCanResetImmediately() {
        var spring = new CarryOnTurnSpring();
        spring.step(0, 170);
        assertTrue(spring.sample(1) > 0 && spring.sample(1) <= 24);
        spring.reset();
        assertEquals(0, spring.sample(0.5f), 0.001f);
    }
}
