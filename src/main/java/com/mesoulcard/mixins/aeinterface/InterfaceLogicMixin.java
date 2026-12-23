package com.mesoulcard.mixins.aeinterface;

import appeng.api.networking.IManagedGridNode;
import appeng.api.upgrades.IUpgradeableObject;
import appeng.helpers.InterfaceLogic;
import appeng.helpers.InterfaceLogicHost;
import appeng.parts.AEBasePart;
import com.mesoulcard.common.SoulDistributor;
import com.mesoulcard.common.interfaces.ISoulDistributor;
import com.mesoulcard.common.interfaces.ISoulDistributorAccessor;
import com.mesoulcard.core.Registration;
import com.mesoulcard.helper.PatternProviderMixinHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Desc;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = InterfaceLogic.class, remap = false)
public class InterfaceLogicMixin implements IUpgradeableObject, ISoulDistributorAccessor {
    @Shadow
    @Final
    private IManagedGridNode mainNode;

    @Unique
    private SoulDistributor meSoulCard$distributor;

    @Inject(target = @Desc(value = "<init>", args = {
            IManagedGridNode.class, InterfaceLogicHost.class, Item.class
    }), at = @At("TAIL"))
    private void init3Params(IManagedGridNode gridNode, InterfaceLogicHost host, Item is, CallbackInfo ci) {
        meSoulCard$initDistributor(host);
    }

    @Inject(target = @Desc(value = "<init>", args = {
            IManagedGridNode.class, InterfaceLogicHost.class, Item.class, int.class
    }), at = @At("TAIL"))
    private void init4Params(IManagedGridNode gridNode, InterfaceLogicHost host, Item is, int slots, CallbackInfo ci) {
        meSoulCard$initDistributor(host);
    }

    @Unique
    private void meSoulCard$initDistributor(InterfaceLogicHost host) {
        if (this.meSoulCard$distributor == null && host instanceof AEBasePart part) {
            this.meSoulCard$distributor = new SoulDistributor(this.mainNode,
                    () -> getUpgrades().isInstalled(Registration.SOUL_CARD.get()),
                    part);
            this.mainNode.addService(ISoulDistributor.class, this.meSoulCard$distributor);
        }
    }

    @Inject(method = "writeToNBT", at = @At("TAIL"), remap = false)
    private void onSave(ValueOutput tag, CallbackInfo ci) {
        if (this.meSoulCard$distributor != null) {
            var distTag = tag.child("MeSoulCard");
            this.meSoulCard$distributor.writeToNBT(distTag);
        }
    }

    @Inject(method = "readFromNBT", at = @At("TAIL"), remap = false)
    private void onLoad(ValueInput tag, CallbackInfo ci) {
        if (this.meSoulCard$distributor != null) {
            var distTag = tag.childOrEmpty("MeSoulCard");
            this.meSoulCard$distributor.readFromNBT(distTag);
        }
    }

    @Inject(method = "onUpgradesChanged", at = @At("TAIL"))
    private void onUpgradesChanged(CallbackInfo ci) {
        if (this.meSoulCard$distributor != null) {
            PatternProviderMixinHelper.updateSoulDistributor(this.mainNode);
        }
    }

    @Override
    @Unique
    public SoulDistributor meSoulCard$getDistributor() {
        return this.meSoulCard$distributor;
    }
}
