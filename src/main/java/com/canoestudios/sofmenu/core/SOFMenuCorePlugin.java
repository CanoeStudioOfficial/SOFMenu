package com.canoestudios.sofmenu.core;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

/**
 * Installs the small transformer that protects the loading renderer during
 * Minecraft's hard-coded resize/fullscreen path.
 */
public final class SOFMenuCorePlugin implements IFMLLoadingPlugin {

    @Override
    public String[] getASMTransformerClass() {
        return new String[] {
                "com.canoestudios.sofmenu.core.LoadingRendererTransformer"
        };
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        // No launch arguments are needed.
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
