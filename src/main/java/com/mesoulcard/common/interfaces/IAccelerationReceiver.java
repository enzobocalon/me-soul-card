package com.mesoulcard.common.interfaces;

import com.mesoulcard.common.AccelerationStatus;
import net.minecraft.server.level.ServerPlayer;

public interface IAccelerationReceiver {
    void meSoulCard$receiveStates(int multiplier);

    void meSoulCard$syncClientState(ServerPlayer player);

    void meSoulCard$receiveClientSync(int multiplier, AccelerationStatus status);

    int meSoulCard$getClientMultiplier();

    AccelerationStatus meSoulCard$getClientStatus();
}
