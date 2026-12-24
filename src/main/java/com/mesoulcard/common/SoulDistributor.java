package com.mesoulcard.common;

import appeng.api.config.Actionable;
import appeng.api.networking.IManagedGridNode;
import appeng.api.networking.security.IActionSource;
import appeng.me.helpers.MachineSource;
import appeng.parts.AEBasePart;
import com.buuz135.industrialforegoingsouls.config.ConfigSoulSurge;
import com.buuz135.soulplied_energistics.applied.SoulKey;
import com.mesoulcard.MESoulCard;
import com.mesoulcard.common.interfaces.ISoulDistributor;
import com.mesoulcard.helper.SoulAccelerationHelper;
import com.mesoulcard.helper.TargetInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.function.BooleanSupplier;

public class SoulDistributor implements ISoulDistributor {
    private SoulService service;
    private final BooleanSupplier hasUpgrade;
    private final IManagedGridNode mainNode;
    private final AEBasePart part;
    private BlockEntity targetEntity;

    private final IActionSource actionSource;
    private static final int SOUL_TIME = ConfigSoulSurge.SOUL_TIME;
    private AccelerationStatus status = AccelerationStatus.IDLE;
    private int accelerationMultiplier = 1;

    private BlockPos lastTargetPos = null;
    private int tickingTime = 0;

    private String cachedDistributorId = null;

    // Debug variables
    private long accelerationStartTime = 0;
    private int ticksAccelerated = 0;

    public SoulDistributor(IManagedGridNode mainNode, BooleanSupplier hasUpgrade, AEBasePart part) {
        this.mainNode = mainNode;
        this.hasUpgrade = hasUpgrade;
        this.part = part;
        this.actionSource = new MachineSource(this.part);
    }

    @Override
    public void accelerate() {
        status = AccelerationStatus.IDLE;
        if (!hasUpgrade.getAsBoolean()) {
            releaseCurrentLock();
            tickingTime = 0;
            return;
        }

        TargetInfo target = this.getTargetInfo();
        if (target == null || !isValidTarget(target)) {
            status = AccelerationStatus.INVALID_TARGET;
            releaseCurrentLock();
            tickingTime = 0;
            return;
        }

        String myId = getDistributorId();

        if (!SoulAccelerationManager.tryAcquire(target.level(), target.pos(), myId)) {
            status = AccelerationStatus.OCCUPIED;
            tickingTime = 0;
            return;
        }

        lastTargetPos = target.pos();
        tickAccelerate(target);
    }

    private boolean isValidTarget(TargetInfo target) {
        return SoulAccelerationHelper.canAccelerateTarget(target.level(), target.pos(), target.state());
    }

    private void tickAccelerate(TargetInfo target) {
        if (tickingTime <= 0) {
            if (!consumeSoulsFromNetwork()) {
                status = AccelerationStatus.NO_SOULS;
                releaseCurrentLock();
                return;
            }
            tickingTime = SOUL_TIME;
            if (MESoulCard.isDebugLogEnabled()) {
                accelerationStartTime = System.nanoTime();
                ticksAccelerated = 0;
                MESoulCard.LOGGER.debug("[SoulDistributor] Starting acceleration cycle");
            }
        }

        if (tickingTime > 0) {
            boolean didAccelerate = SoulAccelerationHelper.accelerate(
                    target.level(),
                    target.pos(),
                    target.state(),
                    accelerationMultiplier);

            if (didAccelerate) {
                status = AccelerationStatus.ACTIVE;
                tickingTime -= 1;
                if (MESoulCard.isDebugLogEnabled()) {
                    ticksAccelerated++;
                }
                if (tickingTime == 0 && MESoulCard.isDebugLogEnabled()) {
                    long elapsed = (System.nanoTime() - accelerationStartTime) / 1_000_000;
                    MESoulCard.LOGGER.debug("[SoulDistributor] Ticks: {} | Elapsed: {}ms | Avg: {}ms/tick",
                            ticksAccelerated, elapsed, elapsed / (double) ticksAccelerated);
                }
            } else {
                status = AccelerationStatus.INVALID_TARGET;
                releaseCurrentLock();
                tickingTime = 0;
            }
        }
    }

    private String getDistributorId() {
        if (cachedDistributorId == null) {
            BlockPos pos = this.part.getBlockEntity().getBlockPos();
            Direction side = this.part.getSide();
            cachedDistributorId = pos.toShortString() + "_" + side.getName();
        }
        return cachedDistributorId;
    }

    private void releaseCurrentLock() {
        if (lastTargetPos == null) return;

        Level level = this.part.getLevel();
        if (level == null || level.isClientSide()) return;

        SoulAccelerationManager.release(level, lastTargetPos, getDistributorId());
        lastTargetPos = null;
    }

    private boolean consumeSoulsFromNetwork() {
        if (!this.mainNode.isActive())
            return false;

        var grid = this.mainNode.getGrid();
        if (grid == null)
            return false;

        var storageService = grid.getStorageService();
        if (storageService == null)
            return false;

        var inv = storageService.getInventory();
        long available = inv.extract(
                SoulKey.INSTANCE,
                accelerationMultiplier,
                Actionable.SIMULATE,
                actionSource);

        if (available < accelerationMultiplier) {
            return false;
        }

        long extracted = inv.extract(
                SoulKey.INSTANCE,
                accelerationMultiplier,
                Actionable.MODULATE,
                actionSource);

        return extracted >= accelerationMultiplier;
    }

    @Override
    public void setAccelerationMultiplier(int multiplier) {
        this.accelerationMultiplier = normalizeMultiplier(multiplier);

        if (this.part.getHost() != null) {
            this.part.getHost().markForSave();
        }
    }

    @Override
    public int getAccelerationMultiplier() {
        return this.accelerationMultiplier;
    }

    private int normalizeMultiplier(int multiplier) {
        return multiplier >= 1 && multiplier <= 6 ? multiplier : 1;
    }

    @Override
    public void setServiceHost(@Nullable SoulService service) {
        this.service = service;
        this.updateSleep();
    }

    @Override
    public boolean isActive() {
        return this.mainNode.isActive();
    }

    public void updateSleep() {
        if (this.service != null) {
            boolean hasCard = this.hasUpgrade.getAsBoolean();
            if (hasCard) {
                this.service.wake(this);
            } else {
                this.service.sleep(this);
                status = AccelerationStatus.IDLE;
                releaseCurrentLock();
            }
        }
    }

    @Override
    public AccelerationStatus getStatus() {
        return isActive() ? status : AccelerationStatus.OFFLINE;
    }

    @Override
    public void cleanup() {
        status = AccelerationStatus.IDLE;
        releaseCurrentLock();
    }

    private TargetInfo getTargetInfo() {
        if (this.targetEntity == null && this.service != null) {
            this.targetEntity = this.part.getBlockEntity();
        }

        if (this.targetEntity != null) {
            Level level = this.targetEntity.getLevel();
            if (level == null)
                return null;

            BlockPos targetPos = this.targetEntity.getBlockPos().relative(this.part.getSide());
            BlockState state = level.getBlockState(targetPos);

            return new TargetInfo(level, targetPos, state);
        }

        return null;
    }

    public void writeToNBT(ValueOutput tag) {
        tag.putInt("soulcard_multiplier", this.accelerationMultiplier);
        tag.putInt("soulcard_ticking_time", this.tickingTime);
    }

    public void readFromNBT(ValueInput tag) {
        this.accelerationMultiplier = normalizeMultiplier(tag.getIntOr("soulcard_multiplier", 1));
        this.tickingTime = tag.getIntOr("soulcard_ticking_time", 0);
    }
}
