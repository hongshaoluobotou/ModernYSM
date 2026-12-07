package com.elfmcys.yesstevemodel.client.renderer;

import com.elfmcys.yesstevemodel.config.GeneralConfig.AnimationLod;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PlayerRenderBudgetTest {
    @Test
    void animationQualityDecreasesWithDistance() {
        assertEquals(0, PlayerRenderBudget.animationRate(AnimationLod.OFF, 100000));
        assertEquals(0, PlayerRenderBudget.animationRate(AnimationLod.AGGRESSIVE, 64));
        assertEquals(30, PlayerRenderBudget.animationRate(AnimationLod.BALANCED, 65));
        assertEquals(20, PlayerRenderBudget.animationRate(AnimationLod.AGGRESSIVE, 65));
        assertEquals(10, PlayerRenderBudget.animationRate(AnimationLod.BALANCED, 4096));
        assertEquals(5, PlayerRenderBudget.animationRate(AnimationLod.AGGRESSIVE, 1025));
    }
}
