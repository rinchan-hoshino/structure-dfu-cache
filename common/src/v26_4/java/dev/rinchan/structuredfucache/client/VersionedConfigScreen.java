package dev.rinchan.structuredfucache.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Screen render-state bridge for Minecraft 26.4+.
 */
abstract class VersionedConfigScreen extends Screen {
    protected VersionedConfigScreen(Component title) {
        super(title);
    }

    protected abstract void renderDashboard(GuiGraphicsExtractor graphics);

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        renderDashboard(graphics);
    }
}
