package com.canoestudios.sofmenu.client.loading;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/**
 * Owns the elements drawn by SOFMenu's loading screen.
 *
 * <p>The reference mod fills this list through BNBGamingLib's script API.
 * SOFMenu's default element now renders the bundled loading artwork, while
 * additional elements can still be added without changing the replacement
 * renderer.</p>
 */
@SideOnly(Side.CLIENT)
public final class LoadingScreenHandler {

    private static LoadingScreenHandler instance;

    private final List<LoadingScreenElement> elements = new ArrayList<LoadingScreenElement>();
    private boolean setup;

    private LoadingScreenHandler() {
    }

    public static void load() {
        instance = new LoadingScreenHandler();
    }

    public static LoadingScreenHandler getInstance() {
        if (instance == null) {
            load();
        }
        return instance;
    }

    /** Adds a custom element after the default background. */
    public void addElement(LoadingScreenElement element) {
        if (element != null) {
            this.ensureSetup();
            this.elements.add(element);
        }
    }

    /** Removes all configured elements, including the default background. */
    public void clearElements() {
        this.elements.clear();
        this.setup = true;
    }

    public void renderScreen(Minecraft minecraft, int width, int height) {
        this.renderScreen(minecraft, width, height, -1);
    }

    public void renderScreen(Minecraft minecraft, int width, int height, int progress) {
        this.ensureSetup();

        GlStateManager.enableAlpha();
        for (LoadingScreenElement element : this.elements) {
            element.render(minecraft, width, height, progress);
        }
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private void ensureSetup() {
        if (this.setup) {
            return;
        }

        this.setup = true;
        this.elements.add(new LoadingScreenElement() {
            @Override
            public void render(Minecraft minecraft, int width, int height) {
                LoadingScreenBackground.render(minecraft, width, height, -1);
            }

            @Override
            public void render(Minecraft minecraft, int width, int height, int progress) {
                LoadingScreenBackground.render(minecraft, width, height, progress);
            }
        });
    }
}
