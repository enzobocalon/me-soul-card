package com.mesoulcard.widgets;

import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.ITooltip;
import appeng.util.Icon;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public abstract class SCIconButton extends Button implements ITooltip {
    public SCIconButton(OnPress onPress) {
        super(0, 0, 16, 16, Component.empty(), onPress, DEFAULT_NARRATION);
    }

    @Override
    public void extractContents(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        if (this.visible) {
            var icon = this.getIcon();
            var item = getItemOverlay();
            var yOffset = isHovered() ? 1 : 0;


            Icon bgIcon = isHovered() ? Icon.TOOLBAR_BUTTON_BACKGROUND_HOVER
                    : isFocused() ? Icon.TOOLBAR_BUTTON_BACKGROUND_FOCUS : Icon.TOOLBAR_BUTTON_BACKGROUND;

            Blitter.icon(bgIcon)
                    .dest(getX() - 1, getY() + yOffset, 18, 20)
                    .blit(guiGraphics);

            if (item != null) {
                guiGraphics.item(new ItemStack(item), getX(), getY() + 1 + yOffset);
            } else if (icon != null) {
                icon.getBlitter().dest(getX(), getY() + 1 + yOffset).blit(guiGraphics);
            }
        }
    }

    protected abstract SCIcon getIcon();

    public void setVisibility(boolean vis) {
        this.visible = vis;
        this.active = vis;
    }

    @Nullable
    protected Item getItemOverlay() {
        return null;
    }

    @Override
    public List<Component> getTooltipMessage() {
        return Collections.singletonList(getMessage());
    }

    @Override
    public Rect2i getTooltipArea() {
        return new Rect2i(
                getX(),
                getY(),
                16,
                16);
    }

    @Override
    public boolean isTooltipAreaVisible() {
        return this.visible;
    }
}
