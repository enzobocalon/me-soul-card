package com.mesoulcard.smoke;

import appeng.client.gui.widgets.UpgradesPanel;
import com.mesoulcard.MESoulCard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.List;

@EventBusSubscriber(modid = MESoulCard.MOD_ID, value = Dist.CLIENT)
public class ClientCheck {

    @SubscribeEvent
    static void onClientTick(ClientTickEvent.Post event) {
        var client = Minecraft.getInstance();
        if (client.getOverlay() != null) {
            return;
        }

        var screen = client.screen;
        if (!(screen instanceof TitleScreen || screen instanceof AccessibilityOnboardingScreen)) {
            return;
        }

        // AE2 loads UpgradesPanel lazily. Construct it here to exercise UpgradesPanelMixin.
        new UpgradesPanel(List.of());
        MESoulCard.LOGGER.info("AE2 upgrades panel initialized");
        client.stop();
    }
}
