package com.canoestudios.sofmenu.client.loading;

import java.io.IOException;

import net.minecraft.client.LoadingScreenRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.shader.Framebuffer;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * 1.12.2 loading renderer based on the vanilla implementation, with the
 * background delegated to {@link LoadingScreenBackground}.
 */
@SideOnly(Side.CLIENT)
public class LoadingScreenRendererCustom extends LoadingScreenRenderer {

    private final Minecraft minecraft;
    private final Framebuffer framebuffer;
    private String message = "";
    private String currentlyDisplayedText = "";
    private long systemTime = Minecraft.getSystemTime();

    /*
     * Minecraft.resize() creates a fresh renderer. Keep the latest text so a
     * resize does not briefly reset the custom loading screen to an empty
     * vanilla-looking state while the current operation continues.
     */
    private static volatile String lastMessage = "";
    private static volatile String lastCurrentlyDisplayedText = "";

    public LoadingScreenRendererCustom(Minecraft minecraft) {
        super(minecraft);
        this.minecraft = minecraft;
        this.framebuffer = new Framebuffer(minecraft.displayWidth, minecraft.displayHeight, false);
        this.framebuffer.setFramebufferFilter(9728);
        this.message = lastMessage;
        this.currentlyDisplayedText = lastCurrentlyDisplayedText;
    }

    @Override
    public void resetProgressAndMessage(String message) {
        this.currentlyDisplayedText = message;
        lastCurrentlyDisplayedText = message;
        super.resetProgressAndMessage(message);
    }

    @Override
    public void displaySavingString(String message) {
        this.currentlyDisplayedText = message;
        lastCurrentlyDisplayedText = message;
        super.displaySavingString(message);
    }

    @Override
    public void displayLoadingString(String message) {
        this.message = message;
        lastMessage = message;
        this.systemTime = 0L;
        super.displayLoadingString(message);
        this.systemTime = 0L;
    }

    @Override
    public void setLoadingProgress(int progress) {
        long time = Minecraft.getSystemTime();
        if (time - this.systemTime < 100L) {
            return;
        }

        this.systemTime = time;
        ScaledResolution scaledResolution = new ScaledResolution(this.minecraft);
        int scaleFactor = scaledResolution.getScaleFactor();
        int width = scaledResolution.getScaledWidth();
        int height = scaledResolution.getScaledHeight();

        if (OpenGlHelper.isFramebufferEnabled()) {
            this.framebuffer.framebufferClear();
        } else {
            GlStateManager.clear(256);
        }

        this.framebuffer.bindFramebuffer(false);
        GlStateManager.matrixMode(5889);
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0D, scaledResolution.getScaledWidth_double(),
                scaledResolution.getScaledHeight_double(), 0.0D, 100.0D, 300.0D);
        GlStateManager.matrixMode(5888);
        GlStateManager.loadIdentity();
        GlStateManager.translate(0.0F, 0.0F, -200.0F);

        if (!OpenGlHelper.isFramebufferEnabled()) {
            GlStateManager.clear(16640);
        }

        try {
            if (!FMLClientHandler.instance().handleLoadingScreen(scaledResolution)) {
                LoadingScreenHandler.getInstance().renderScreen(this.minecraft, width, height, progress);
                GlStateManager.enableBlend();
                GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                        GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                        GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
                String detailText = this.message.isEmpty() ? this.currentlyDisplayedText : this.message;
                int textY = height / 2 - 12;
                String loadingText = LoadingScreenBackground.getAnimatedLoadingText();
                this.minecraft.fontRenderer.drawStringWithShadow(loadingText,
                        (width - this.minecraft.fontRenderer.getStringWidth(loadingText)) / 2.0F,
                        textY, 0xFFFFFF);
                if (!detailText.isEmpty()) {
                    this.minecraft.fontRenderer.drawStringWithShadow(detailText,
                            (width - this.minecraft.fontRenderer.getStringWidth(detailText)) / 2.0F,
                            textY + 14.0F, 0xFFFFFF);
                }
                String progressText = progress < 0 ? "" : progress + "%";
                if (!progressText.isEmpty()) {
                    this.minecraft.fontRenderer.drawStringWithShadow(progressText,
                            (width - this.minecraft.fontRenderer.getStringWidth(progressText)) / 2.0F,
                            textY + 28.0F, 0xFFFFFF);
                }
            }
        } catch (IOException exception) {
            throw new RuntimeException(exception);
        }

        this.framebuffer.unbindFramebuffer();
        if (OpenGlHelper.isFramebufferEnabled()) {
            this.framebuffer.framebufferRender(width * scaleFactor, height * scaleFactor);
        }
        this.minecraft.updateDisplay();

        try {
            Thread.yield();
        } catch (Exception ignored) {
            // Keep the vanilla renderer's best-effort yield behavior.
        }
    }

}
