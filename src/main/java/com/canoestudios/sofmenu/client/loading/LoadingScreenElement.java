package com.canoestudios.sofmenu.client.loading;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** A single element rendered by the custom loading screen. */
@SideOnly(Side.CLIENT)
public interface LoadingScreenElement {

    void render(Minecraft minecraft, int width, int height);

    /**
     * Renders this element with the current loading progress. Elements that do
     * not use progress can keep implementing the original three-argument
     * method.
     */
    default void render(Minecraft minecraft, int width, int height, int progress) {
        this.render(minecraft, width, height);
    }
}
