package com.canoestudios.sofmenu.client.loading;

import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiDownloadTerrainOverride extends GuiDownloadTerrain {

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LoadingScreenHandler.getInstance().renderScreen(this.mc, this.width, this.height);
        this.fontRenderer.drawStringWithShadow(LoadingScreenBackground.getAnimatedLoadingText(),
                LoadingScreenBackground.getWidgetLeft(this.width) + 10,
                LoadingScreenBackground.getWidgetTop(this.width, this.height) + 10, 0xFFFFFF);
        this.fontRenderer.drawStringWithShadow(I18n.format("multiplayer.downloadingTerrain"),
                LoadingScreenBackground.getWidgetLeft(this.width) + 10,
                LoadingScreenBackground.getWidgetTop(this.width, this.height) + 25, 0xFFFFFF);
    }
}
