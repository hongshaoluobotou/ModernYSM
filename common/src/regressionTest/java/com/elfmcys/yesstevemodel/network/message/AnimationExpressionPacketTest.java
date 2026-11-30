package com.elfmcys.yesstevemodel.network.message;

import io.netty.buffer.Unpooled;
import it.unimi.dsi.fastutil.floats.FloatArrayList;
import net.minecraft.network.FriendlyByteBuf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnimationExpressionPacketTest {
    @Test
    void unsignedArgumentCountSurvivesBothDirections() {
        var values = new FloatArrayList();
        for (int i = 0; i < 200; i++) {
            values.add((float) i);
        }
        var buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            C2SSyncAnimationExpressionPacket.encode(new C2SSyncAnimationExpressionPacket(values), buffer);
            var decoded = C2SSyncAnimationExpressionPacket.decode(buffer);
            assertEquals(0, buffer.readableBytes());
            C2SSyncAnimationExpressionPacket.encode(decoded, buffer);
            assertEquals(200, buffer.readUnsignedByte());
            buffer.clear();
            S2CSyncAnimationExpressionPacket.encode(new S2CSyncAnimationExpressionPacket(42, values), buffer);
            var response = S2CSyncAnimationExpressionPacket.decode(buffer);
            assertEquals(values, response.floatData());
            assertEquals(42, response.entityId());
            assertEquals(0, buffer.readableBytes());
        } finally {
            buffer.release();
        }
    }
}
