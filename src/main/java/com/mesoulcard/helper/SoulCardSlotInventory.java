package com.mesoulcard.helper;

import appeng.api.inventories.BaseInternalInventory;
import appeng.api.upgrades.IUpgradeInventory;
import com.mesoulcard.core.ModConstants;
import com.mesoulcard.core.Registration;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

public class SoulCardSlotInventory extends BaseInternalInventory implements IUpgradeInventory {
    private final ItemLike upgradableItem;
    private final Runnable changeCallback;
    private ItemStack stack = ItemStack.EMPTY;

    public SoulCardSlotInventory(ItemLike upgradableItem, Runnable changeCallback) {
        this.upgradableItem = upgradableItem;
        this.changeCallback = changeCallback;
    }

    @Override
    public ItemLike getUpgradableItem() {
        return this.upgradableItem;
    } // which pattern provider owns the upgrade

    @Override
    public int getInstalledUpgrades(ItemLike upgrade) {
        return !this.stack.isEmpty() && this.stack.is(upgrade.asItem()) ? this.stack.getCount() : 0;
    }

    @Override
    public int getMaxInstalled(ItemLike upgrade) {
        return upgrade == Registration.SOUL_CARD.get() ? ModConstants.SOUL_CARD_PATTERN_PROVIDER_UPGRADE_LIMIT : 0;
    }

    @Override
    public void readFromNBT(ValueInput data, String subtag) {
        // Preserve the original list of item compounds and the Slot field.
        this.stack = ItemStack.EMPTY;
        for (var entry : data.childrenListOrEmpty(subtag)) {
            if (entry.getIntOr("Slot", -1) == 0) {
                var saved = entry.read(ItemStack.MAP_CODEC).orElse(ItemStack.EMPTY);
                if (isItemValid(0, saved)) {
                    this.stack = saved.copyWithCount(getSlotLimit(0));
                }
                break;
            }
        }
    }

    @Override
    public void writeToNBT(ValueOutput data, String subtag) {
        if (!this.stack.isEmpty()) {
            var entry = data.childrenList(subtag).addChild();
            entry.putInt("Slot", 0);
            entry.store(ItemStack.MAP_CODEC, this.stack);
        }
    }

    @Override
    public int size() {
        return 1;
    }

    @Override
    public int getSlotLimit(int slot) {
        return ModConstants.SOUL_CARD_PATTERN_PROVIDER_UPGRADE_LIMIT;
    }

    @Override
    public ItemStack getStackInSlot(int slotIndex) {
        return slotIndex == 0 ? this.stack : ItemStack.EMPTY;
    }

    @Override
    public void setItemDirect(int slotIndex, ItemStack stack) {
        if (slotIndex != 0) {
            return;
        }

        var newStack = stack.isEmpty() ? ItemStack.EMPTY : stack.copy();
        if (!newStack.isEmpty()) {
            newStack.setCount(Math.min(newStack.getCount(), this.getSlotLimit(slotIndex)));
        }

        this.stack = newStack;
        this.changeCallback.run();
    }

    @Override
    public boolean isItemValid(int slot, ItemStack stack) {
        return slot == 0 && stack.is(Registration.SOUL_CARD.get());
    }
}
