package rip.ysm.api.network.impl;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;

/** 供各加载器传输的原始 YSM 消息，包含消息编号与编码后的数据。 */
public record YsmRawPayload(byte[] data) implements CustomPacketPayload {

    public static Type<YsmRawPayload> TYPE;

    public static final StreamCodec<FriendlyByteBuf, YsmRawPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeByteArray(payload.data),
            buf -> new YsmRawPayload(buf.readByteArray()));

    public static void init(Identifier channelId) {
        TYPE = new Type<>(channelId);
    }

    public static YsmRawPayload of(FriendlyByteBuf buf) {
        // 只复制可读字节；调用方仍负责释放缓冲区。
        byte[] bytes = new byte[buf.readableBytes()];
        buf.getBytes(buf.readerIndex(), bytes);
        return new YsmRawPayload(bytes);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
