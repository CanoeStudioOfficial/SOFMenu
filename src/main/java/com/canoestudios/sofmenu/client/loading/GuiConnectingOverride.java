package com.canoestudios.sofmenu.client.loading;

import java.io.IOException;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Connection-screen wrapper. 1.12.2 keeps the connection state private, so
 * the wrapper uses Forge's SRG-aware reflection helper instead of an Access
 * Transformer.
 */
@SideOnly(Side.CLIENT)
public class GuiConnectingOverride extends GuiScreen {

    private static final String NETWORK_MANAGER = "field_146371_g";
    private static final String CANCEL = "field_146373_h";
    private static final String PREVIOUS_SCREEN = "field_146374_i";

    private final GuiConnecting wrapped;

    public GuiConnectingOverride(GuiConnecting wrapped) {
        this.wrapped = wrapped;
    }

    @Override
    public void updateScreen() {
        this.wrapped.updateScreen();
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        // The wrapped screen owns no text input; keep the connection screen passive.
    }

    @Override
    public void initGui() {
        this.wrapped.initGui();
        this.buttonList.clear();
        this.buttonList.add(new GuiButton(0, this.width / 2 - 100, this.height / 4 + 132,
                I18n.format("gui.cancel")));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id != 0) {
            return;
        }

        ObfuscationReflectionHelper.setPrivateValue(GuiConnecting.class, this.wrapped, true, CANCEL);
        NetworkManager networkManager = getNetworkManager();
        if (networkManager != null) {
            ITextComponent reason = new TextComponentString("Aborted");
            networkManager.closeChannel(reason);
        }
        this.mc.displayGuiScreen(getPreviousScreen());
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        LoadingScreenHandler.getInstance().renderScreen(this.mc, this.width, this.height);
        String key = getNetworkManager() == null ? "connect.connecting" : "connect.authorizing";
        this.fontRenderer.drawStringWithShadow(LoadingScreenBackground.getAnimatedLoadingText(),
                LoadingScreenBackground.getWidgetLeft(this.width) + 10,
                LoadingScreenBackground.getWidgetTop(this.width, this.height) + 10, 0xFFFFFF);
        this.fontRenderer.drawStringWithShadow(I18n.format(key),
                LoadingScreenBackground.getWidgetLeft(this.width) + 10,
                LoadingScreenBackground.getWidgetTop(this.width, this.height) + 25, 0xFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private NetworkManager getNetworkManager() {
        return ObfuscationReflectionHelper.getPrivateValue(GuiConnecting.class, this.wrapped, NETWORK_MANAGER);
    }

    private GuiScreen getPreviousScreen() {
        return ObfuscationReflectionHelper.getPrivateValue(GuiConnecting.class, this.wrapped, PREVIOUS_SCREEN);
    }
}
