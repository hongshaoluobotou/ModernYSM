package com.elfmcys.yesstevemodel.network.message;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.objects.Object2FloatArrayMap;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FeedbackDataTest {
    @Test
    void supportsUnsignedByteVariableCount() {
        var values = new Object2FloatArrayMap<String>();
        for (int i = 0; i < 200; i++) {
            values.put("variable.test" + i, (float) i);
        }
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            FeedbackData.writeToBuf(new FeedbackData(42, values, null, 7), buffer);
            var decoded = FeedbackData.readFromBuf(buffer, false);
            assertEquals(values, decoded.stringValues());
            assertEquals(42, decoded.entityId());
            assertEquals(7, decoded.flags());
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
