package com.mesoulcard.widgets;

import appeng.client.gui.widgets.ITooltip;
import com.mesoulcard.network.payloads.AccelerationPacket;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class SoulSurgeButton extends SCIconButton implements ITooltip {
    int currentMultiplier = 1;
    private List<Component> tooltip = Collections.emptyList();

    public SoulSurgeButton(OnPress onPress) {
        super(onPress);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        currentMultiplier++;
        if (currentMultiplier > 6) {
            currentMultiplier = 1;
        }

        ClientPacketDistributor.sendToServer(new AccelerationPacket(currentMultiplier));
        super.onPress(input);
    }

    public void setMultiplier(int multiplier) {
        this.currentMultiplier = multiplier;
    }

    public int getMultiplier() {
        return this.currentMultiplier;
    }

    public void setTooltip(List<Component> tooltip) {
        this.tooltip = tooltip;
    }

    @Override
    public List<Component> getTooltipMessage() {
        return tooltip;
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return super.isTooltipAreaVisible() && !getTooltipMessage().isEmpty();
    }

    @Override
    protected SCIcon getIcon() {
        return switch (currentMultiplier) {
            case 2 -> SCIcon.TWO;
            case 3 -> SCIcon.THREE;
            case 4 -> SCIcon.FOUR;
            case 5 -> SCIcon.FIVE;
            case 6 -> SCIcon.SIX;
            default -> SCIcon.ONE;
        };
    }
}
