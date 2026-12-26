package com.mesoulcard.mixins.pprovider;

import appeng.helpers.patternprovider.PatternProviderLogic;
import appeng.helpers.patternprovider.PatternProviderLogicHost;
import appeng.menu.AEBaseMenu;
import appeng.menu.implementations.PatternProviderMenu;
import com.mesoulcard.common.interfaces.IAccelerationReceiver;
import com.mesoulcard.helper.AccelerationMenuHelper;
import com.mesoulcard.common.AccelerationStatus;
import com.mesoulcard.network.payloads.SyncAccelerationPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.MenuType;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({ PatternProviderMenu.class })
public class PatternProviderMenuMixin extends AEBaseMenu implements IAccelerationReceiver {

    @Unique
    private int meSoulCard$clientMultiplier = 1;

    @Unique
    private AccelerationStatus meSoulCard$clientStatus = AccelerationStatus.IDLE;

    @Unique
    private SyncAccelerationPacket meSoulCard$lastSent;

    public PatternProviderMenuMixin(MenuType<?> menuType, int id, Inventory playerInventory,
                                    PatternProviderLogicHost host) {
        super(menuType, id, playerInventory, host);
    }

    @Final
    @Shadow
    protected PatternProviderLogic logic;

    @Inject(method = "broadcastChanges", at = @At("TAIL"))
    private void broadcastChanges(CallbackInfo ci) {
        if (getPlayer() instanceof ServerPlayer player && player.containerMenu == this) {
            meSoulCard$syncClientState(player);
        }
    }


    /*
     * Receive from client in server
     * */
    @Override
    @Unique
    public void meSoulCard$receiveStates(int multiplier) {
        AccelerationMenuHelper.setMultiplier(this.logic, this.getActionHost(), multiplier);
    }

    @Override
    @Unique
    public void meSoulCard$syncClientState(ServerPlayer player) {
        meSoulCard$lastSent = AccelerationMenuHelper.syncClientState(
                player, this.logic, getActionHost(), meSoulCard$lastSent);
    }


    /*
     * Receive from server in client
     * */
    @Override
    public void meSoulCard$receiveClientSync(int multiplier, AccelerationStatus status) {
        this.meSoulCard$clientMultiplier = multiplier;
        this.meSoulCard$clientStatus = status;
    }

    @Override
    public int meSoulCard$getClientMultiplier() {
        return this.meSoulCard$clientMultiplier;
    }

    @Override
    public AccelerationStatus meSoulCard$getClientStatus() {
        return this.meSoulCard$clientStatus;
    }

}
