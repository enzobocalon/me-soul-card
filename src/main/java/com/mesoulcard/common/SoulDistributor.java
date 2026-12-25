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
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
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
    private AccelerationStatus status = AccelerationStatus.IDLE;
    private int accelerationMultiplier = 1;

    private BlockPos lastTargetPos = null;
    private long credits;

    private String cachedDistributorId = null;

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
            onCardRemoved();
            return;
        }

        TargetInfo target = this.getTargetInfo();
        if (target == null || !isValidTarget(target)) {
            status = AccelerationStatus.INVALID_TARGET;
            releaseCurrentLock();
            return;
        }

        String myId = getDistributorId();

        if (!SoulAccelerationManager.tryAcquire(target.level(), target.pos(), myId)) {
            status = AccelerationStatus.OCCUPIED;
            return;
        }

        lastTargetPos = target.pos();
        tickAccelerate(target);
    }

    private boolean isValidTarget(TargetInfo target) {
        return SoulAccelerationHelper.canAccelerateTarget(target.level(), target.pos(), target.state());
    }

    private void tickAccelerate(TargetInfo target) {
        int multiplier = accelerationMultiplier;
        if (credits < multiplier) {
            refillCredits(multiplier);
            if (credits < multiplier) {
                status = AccelerationStatus.NO_SOULS;
                releaseCurrentLock();
                return;
            }
        }

        if (!SoulAccelerationHelper.accelerate(target.level(), target.pos(), target.state(), multiplier)) {
            status = AccelerationStatus.INVALID_TARGET;
            releaseCurrentLock();
            return;
        }

        credits -= multiplier;
        status = AccelerationStatus.ACTIVE;
        markForSave();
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
        if (level == null || level.isClientSide) return;

        SoulAccelerationManager.release(level, lastTargetPos, getDistributorId());
        lastTargetPos = null;
    }

    private void refillCredits(int multiplier) {
        int creditsPerSoul = ConfigSoulSurge.SOUL_TIME;
        if (creditsPerSoul <= 0 || !mainNode.isActive()) {
            return;
        }

        var grid = mainNode.getGrid();
        if (grid == null || grid.getStorageService() == null) {
            return;
        }

        var inv = grid.getStorageService().getInventory();
        if (inv.extract(SoulKey.INSTANCE, multiplier, Actionable.SIMULATE, actionSource) < multiplier) {
            return;
        }

        long extracted = inv.extract(SoulKey.INSTANCE, multiplier, Actionable.MODULATE, actionSource);
        if (extracted > 0) {
            credits += extracted * creditsPerSoul;
            markForSave();
            if (MESoulCard.isDebugLogEnabled()) {
                MESoulCard.LOGGER.debug("[SoulDistributor] Consumed {} souls, balance: {} credits", extracted, credits);
            }
        }
    }

    @Override
    public void setAccelerationMultiplier(int multiplier) {
        this.accelerationMultiplier = normalizeMultiplier(multiplier);
        markForSave();
    }

    private void markForSave() {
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
                onCardRemoved();
            }
        }
    }

    private void onCardRemoved() {
        cleanup();
        if (credits > 0) {
            credits = 0;
            markForSave();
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

    public void writeToNBT(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("soulcard_multiplier", this.accelerationMultiplier);
        tag.putLong("soulcard_credits", credits);
    }

    public void readFromNBT(CompoundTag tag, HolderLookup.Provider registries) {
        this.accelerationMultiplier = normalizeMultiplier(tag.getInt("soulcard_multiplier"));
        // Older saves stored remaining ticks at the selected multiplier.
        long remainingTicks = tag.getInt("soulcard_ticking_time");
        credits = Math.max(0L, tag.contains("soulcard_credits")
                ? tag.getLong("soulcard_credits")
                : remainingTicks * accelerationMultiplier);
    }
}
