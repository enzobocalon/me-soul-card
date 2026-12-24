package com.mesoulcard.widgets;

import appeng.client.gui.AEBaseScreen;
import com.mesoulcard.common.AccelerationStatus;
import com.mesoulcard.network.payloads.AccelerationPacket;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public class SoulSurgeButton extends SCIconButton {
    private int currentMultiplier = 1;
    private AccelerationStatus status = AccelerationStatus.IDLE;

    public SoulSurgeButton(OnPress onPress) {
        super(onPress);
    }

    @Override
    public void onPress(InputWithModifiers input) {
        boolean reverse = Minecraft.getInstance().screen instanceof AEBaseScreen<?> screen
                && screen.isHandlingRightClick();
        int step = reverse ? -1 : 1;
        currentMultiplier = 1 + Math.floorMod(currentMultiplier - 1 + step, 6);

        ClientPacketDistributor.sendToServer(new AccelerationPacket(currentMultiplier));
        super.onPress(input);
    }

    public void setState(int multiplier, AccelerationStatus status) {
        this.currentMultiplier = multiplier;
        this.status = status;
    }

    @Override
    public List<Component> getTooltipMessage() {
        var color = switch (status) {
            case ACTIVE -> ChatFormatting.GREEN;
            case NO_SOULS, OCCUPIED -> ChatFormatting.GOLD;
            default -> ChatFormatting.GRAY;
        };
        var label = Component.translatable("gui.mesoulcard.status." + status.name().toLowerCase(Locale.ROOT));
        return List.of(Component.literal(currentMultiplier + "x")
                .append(Component.literal(" | ").withStyle(ChatFormatting.GRAY))
                .append(label.withStyle(color)));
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
