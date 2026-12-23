package com.mesoulcard.mixins.io;

import appeng.api.parts.IPartItem;
import appeng.core.settings.TickRates;
import appeng.parts.automation.IOBusPart;
import appeng.parts.automation.UpgradeablePart;
import com.mesoulcard.common.SoulDistributor;
import com.mesoulcard.common.interfaces.ISoulDistributor;
import com.mesoulcard.common.interfaces.ISoulDistributorAccessor;
import com.mesoulcard.core.Registration;
import com.mesoulcard.helper.PatternProviderMixinHelper;
import java.util.Set;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IOBusPart.class)
public abstract class IOBusPartMixin extends UpgradeablePart implements ISoulDistributorAccessor {
    @Unique
    private SoulDistributor meSoulCard$distributor;

    public IOBusPartMixin(IPartItem<?> partItem) {
        super(partItem);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    public void IOBusPart(TickRates tickRates, Set<?> supportedKeyTypes, IPartItem<?> partItem, CallbackInfo ci) {
        this.meSoulCard$distributor = new SoulDistributor(this.getMainNode(),
                () -> this.getUpgrades().isInstalled(Registration.SOUL_CARD.get()),
                this);
        this.getMainNode().addService(ISoulDistributor.class, this.meSoulCard$distributor);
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

    @Inject(method = "upgradesChanged", at = @At("TAIL"))
    private void onUpgradesChanged(CallbackInfo ci) {
        if (this.meSoulCard$distributor != null) {
            PatternProviderMixinHelper.updateSoulDistributor(this.getMainNode());
        }
    }

    @Override
    @Unique
    public SoulDistributor meSoulCard$getDistributor() {
        return this.meSoulCard$distributor;
    }
}
