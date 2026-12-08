package com.elfmcys.yesstevemodel.client.animation.molang;

import com.elfmcys.yesstevemodel.client.animation.molang.functions.ysm.FirstPersonModHide;
import com.elfmcys.yesstevemodel.geckolib3.core.event.predicate.AnimationEvent;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.context.AnimationContext;
import com.elfmcys.yesstevemodel.geckolib3.model.provider.data.EntityModelData;
import net.minecraft.world.entity.player.Player;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FirstPersonModHideTest {
    @Test
    void usesTheBodySnapshotIndependentlyOfTheControllerUpdatePass() {
        assertTrue(evaluate(true, true));
        assertTrue(evaluate(false, true));
        assertFalse(evaluate(true, false));
        assertFalse(evaluate(false, false));
    }

    private static boolean evaluate(boolean controllerUpdatePass, boolean body) {
        var data = new EntityModelData();
        var event = new AnimationEvent<>(null, 0, 0, 0, 0, 0, false, controllerUpdatePass, body, data);
        return new FirstPersonModHide().eval(new AnimationContext<Player>(null, null, event, data));
    }
}
