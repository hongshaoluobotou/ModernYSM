package com.elfmcys.yesstevemodel.geckolib3.core.processor;

import com.elfmcys.yesstevemodel.geckolib3.core.molang.storage.VariableStorage;
import com.elfmcys.yesstevemodel.geckolib3.core.molang.util.StringPool;
import com.elfmcys.yesstevemodel.molang.runtime.HashMapStruct;
import com.elfmcys.yesstevemodel.molang.runtime.Struct;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class PreviewRoamingReplayTest {
    @Test
    void replayUsesOriginalInputAndPreservesAuthoritativeResult() {
        int roaming = StringPool.computeIfAbsent("roaming");
        int counter = StringPool.computeIfAbsent("counter");
        int ordinary = StringPool.computeIfAbsent("ordinary");
        var storage = new VariableStorage();
        var before = new HashMapStruct();
        before.putProperty(counter, 0.0f);
        var latest = new HashMapStruct();
        latest.putProperty(counter, 1.0f);
        storage.setScoped(roaming, latest);

        AnimationProcessor.replayWithRoamingSnapshot(storage, evaluator -> {
            var value = (Struct) storage.getScoped(roaming);
            float incremented = ((Number) value.getProperty(counter)).floatValue() + 1;
            value.putProperty(counter, incremented);
            storage.setScoped(ordinary, incremented);
            return null;
        }, before).evalUnsafe(null);

        assertEquals(1.0f, storage.getScoped(ordinary));
        assertSame(latest, storage.getScoped(roaming));
        assertEquals(1.0f, latest.getProperty(counter));
    }
}
