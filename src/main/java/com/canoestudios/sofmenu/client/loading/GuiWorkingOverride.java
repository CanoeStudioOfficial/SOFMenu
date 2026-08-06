package com.canoestudios.sofmenu.client.loading;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenWorking;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class GuiWorkingOverride extends GuiScreenWorking {

    private String title = "";
    private String stage = "";
    private int progress;
    private boolean doneWorking;

    @Override
    public void displaySavingString(String message) {
        this.resetProgressAndMessage(message);
    }

    @Override
    public void resetProgressAndMessage(String message) {
        this.title = message;
        this.displayLoadingString("Working...");
    }

    @Override
    public void displayLoadingString(String message) {
        this.stage = message;
        this.setLoadingProgress(0);
    }

    @Override
    public void setLoadingProgress(int progress) {
        this.progress = progress;
    }

    @Override
    public void setDoneWorking() {
        this.doneWorking = true;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (this.doneWorking) {
            if (!this.mc.isConnectedToRealms()) {
                this.mc.displayGuiScreen((GuiScreen) null);
            }
            return;
        }

        LoadingScreenHandler.getInstance().renderScreen(this.mc, this.width, this.height, this.progress);
        int widgetLeft = LoadingScreenBackground.getWidgetLeft(this.width);
        int widgetTop = LoadingScreenBackground.getWidgetTop(this.width, this.height);
        int widgetWidth = LoadingScreenBackground.getWidgetWidth(this.width);
        this.fontRenderer.drawStringWithShadow(LoadingScreenBackground.getAnimatedLoadingText(),
                widgetLeft + 10, widgetTop + 10, 0xFFFFFF);
        this.fontRenderer.drawStringWithShadow(this.stage.isEmpty() ? this.title : this.stage,
                widgetLeft + 10, widgetTop + 25, 0xFFFFFF);
        String progressText = this.progress + "%";
        this.fontRenderer.drawStringWithShadow(progressText,
                widgetLeft + widgetWidth - this.fontRenderer.getStringWidth(progressText) - 10,
                widgetTop + LoadingScreenBackground.getWidgetHeight(this.width) - 18, 0xFFFFFF);
    }
}
