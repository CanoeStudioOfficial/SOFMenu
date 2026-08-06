package com.canoestudios.sofmenu.client;

import com.canoestudios.sofmenu.SOFMenu;
import com.canoestudios.sofmenu.client.gui.SofMainMenuScreen;
import com.canoestudios.sofmenu.client.loading.GuiConnectingOverride;
import com.canoestudios.sofmenu.client.loading.GuiDownloadTerrainOverride;
import com.canoestudios.sofmenu.client.loading.GuiWorkingOverride;
import com.canoestudios.sofmenu.client.loading.LoadingScreenRendererCustom;
import com.canoestudios.sofmenu.client.resources.MenuTextureCache;
import com.canoestudios.sofmenu.client.session.LastSessionStore;
import com.canoestudios.sofmenu.client.window.WindowCustomizer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenWorking;
import net.minecraft.client.gui.GuiDownloadTerrain;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public class ClientEventHandler {

    private boolean windowCustomized;
    private int loadingScreenWidth = -1;
    private int loadingScreenHeight = -1;

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onGuiOpen(GuiOpenEvent event) {
        GuiScreen gui = event.getGui();

        if (gui instanceof GuiDownloadTerrain && !(gui instanceof GuiDownloadTerrainOverride)) {
            event.setGui(new GuiDownloadTerrainOverride());
            return;
        }
        if (gui instanceof GuiScreenWorking && !(gui instanceof GuiWorkingOverride)) {
            event.setGui(new GuiWorkingOverride());
            return;
        }
        if (gui instanceof GuiConnecting && !(gui instanceof GuiConnectingOverride)) {
            event.setGui(new GuiConnectingOverride((GuiConnecting) gui));
            return;
        }
        if (!(gui instanceof GuiMainMenu) || gui instanceof SofMainMenuScreen) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        if (!isCleanTitleState(minecraft)) {
            return;
        }

        MenuTextureCache.schedulePreload();
        event.setGui(new SofMainMenuScreen());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onRenderTick(TickEvent.RenderTickEvent event) {
        this.ensureLoadingScreenRenderer(Minecraft.getMinecraft());
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }

        Minecraft minecraft = Minecraft.getMinecraft();
        this.ensureLoadingScreenRenderer(minecraft);
        if (!this.windowCustomized) {
            this.windowCustomized = true;
            WindowCustomizer.apply(minecraft, SOFMenu.LOGGER);
            MenuTextureCache.schedulePreload();
        }

        MenuTextureCache.tick(minecraft, SOFMenu.LOGGER);
        LastSessionStore.recordCurrentSession(minecraft);
    }

    /**
     * Minecraft.resize() replaces the loading renderer with the vanilla one.
     * ClientTickEvent still runs while the loading screen is active, so it is
     * the reliable place to reclaim it after a window resize.
     */
    private void ensureLoadingScreenRenderer(Minecraft minecraft) {
        int displayWidth = minecraft.displayWidth;
        int displayHeight = minecraft.displayHeight;
        if (!(minecraft.loadingScreen instanceof LoadingScreenRendererCustom)
                || this.loadingScreenWidth != displayWidth
                || this.loadingScreenHeight != displayHeight) {
            minecraft.loadingScreen = new LoadingScreenRendererCustom(minecraft);
            this.loadingScreenWidth = displayWidth;
            this.loadingScreenHeight = displayHeight;
        }
    }

    private static boolean isCleanTitleState(Minecraft minecraft) {
        return minecraft.world == null && minecraft.player == null && !minecraft.isIntegratedServerRunning();
    }
}
