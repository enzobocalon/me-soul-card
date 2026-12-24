package com.mesoulcard.common.interfaces;

import appeng.api.networking.IGridNodeService;
import com.mesoulcard.common.AccelerationStatus;
import com.mesoulcard.common.SoulService;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jetbrains.annotations.Nullable;

public interface ISoulDistributor extends IGridNodeService {
    void accelerate();

    void setServiceHost(@Nullable SoulService service);

    default boolean isActive() {
        return true;
    }

    void updateSleep();

    void cleanup();

    void setAccelerationMultiplier(int multiplier);

    int getAccelerationMultiplier();

    AccelerationStatus getStatus();

    void writeToNBT(ValueOutput tag);

    void readFromNBT(ValueInput tag);

}
