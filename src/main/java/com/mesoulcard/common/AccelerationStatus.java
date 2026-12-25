package com.mesoulcard.common;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public enum AccelerationStatus {
    ACTIVE,
    IDLE,
    NO_SOULS,
    OCCUPIED,
    INVALID_TARGET,
    OFFLINE;

    private static final AccelerationStatus[] VALUES = values();
    public static final StreamCodec<ByteBuf, AccelerationStatus> STREAM_CODEC = ByteBufCodecs.BYTE.map(
            id -> id >= 0 && id < VALUES.length ? VALUES[id] : IDLE,
            status -> (byte) status.ordinal());
}
