package com.canoestudios.sofmenu.client.loading;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Draws the supplied loading-screen artwork.
 *
 * <p>The numbered images are shown as a looped background animation. The
 * transparent {@code loading.png} frame is drawn above the background, while
 * the 16x16 cache derived from {@code period.png} is enlarged to the loading
 * area according to the supplied 0-100 progress value.</p>
 */
@SideOnly(Side.CLIENT)
public final class LoadingScreenBackground {

    private static final int FRAME_COUNT = 34;
    private static final int FRAME_DURATION_MILLIS = 750;
    private static final int ART_WIDTH = 1920;
    private static final int ART_HEIGHT = 1080;

    /* The source images use a 1920x1080 layout for the loading overlay. */
    private static final int PROGRESS_LEFT = 55;
    private static final int PROGRESS_TOP = 249;
    private static final int PROGRESS_WIDTH = 1810;
    private static final int PROGRESS_HEIGHT = 502;
    private static final int WIDGET_MAX_WIDTH = 320;
    private static final int WIDGET_MIN_WIDTH = 160;
    private static final int WIDGET_RIGHT_MARGIN = 18;
    private static final int WIDGET_BOTTOM_MARGIN = 18;
    private static final int DOT_ANIMATION_MILLIS = 350;

    private static final ResourceLocation LOADING_FRAME =
            new ResourceLocation("sofmenu", "textures/loading/ui/loading.png");
    private static final ResourceLocation PERIOD_TEXTURE =
            new ResourceLocation("sofmenu", "textures/loading/ui/period_cache.png");
    private static final ResourceLocation[] BACKGROUND_FRAMES = createBackgroundFrames();
    private static final List<ResourceLocation> PRELOAD_TEXTURES = createPreloadTextures();

    private LoadingScreenBackground() {
    }

    public static void render(Minecraft minecraft, int width, int height, int progress) {
        TextureManager textureManager = minecraft.getTextureManager();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        int frame = (int) ((Minecraft.getSystemTime() / FRAME_DURATION_MILLIS) % FRAME_COUNT);
        drawTexture(textureManager, BACKGROUND_FRAMES[frame], 0.0F, 0.0F, width, height,
                0.0F, 0.0F, 1.0F, 1.0F, false);

        int widgetWidth = getWidgetWidth(width);
        int widgetHeight = getWidgetHeight(width);
        int widgetLeft = getWidgetLeft(width);
        int widgetTop = getWidgetTop(width, height);

        if (progress >= 0) {
            int clampedProgress = Math.max(0, Math.min(100, progress));
            int fillWidth = widgetWidth * clampedProgress / 100;
            if (fillWidth > 0) {
                drawTexture(textureManager, PERIOD_TEXTURE,
                        widgetLeft, widgetTop, fillWidth, widgetHeight,
                        0.0F, 0.0F, 1.0F, 1.0F, true);
            }
        }

        drawTexture(textureManager, LOADING_FRAME, widgetLeft, widgetTop, widgetWidth, widgetHeight,
                PROGRESS_LEFT / (float) ART_WIDTH,
                PROGRESS_TOP / (float) ART_HEIGHT,
                (PROGRESS_LEFT + PROGRESS_WIDTH) / (float) ART_WIDTH,
                (PROGRESS_TOP + PROGRESS_HEIGHT) / (float) ART_HEIGHT, true);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static List<ResourceLocation> getPreloadTextures() {
        return PRELOAD_TEXTURES;
    }

    public static String getAnimatedLoadingText() {
        int dots = (int) ((Minecraft.getSystemTime() / DOT_ANIMATION_MILLIS) % 4);
        StringBuilder text = new StringBuilder("Loading");
        for (int i = 0; i < dots; ++i) {
            text.append('.');
        }
        return text.toString();
    }

    public static int getWidgetWidth(int screenWidth) {
        return Math.max(WIDGET_MIN_WIDTH, Math.min(WIDGET_MAX_WIDTH, screenWidth / 3));
    }

    public static int getWidgetHeight(int screenWidth) {
        return Math.max(44, getWidgetWidth(screenWidth) * PROGRESS_HEIGHT / PROGRESS_WIDTH);
    }

    public static int getWidgetLeft(int screenWidth) {
        return Math.max(0, screenWidth - getWidgetWidth(screenWidth) - WIDGET_RIGHT_MARGIN);
    }

    public static int getWidgetTop(int screenWidth, int screenHeight) {
        return Math.max(0, screenHeight - getWidgetHeight(screenWidth) - WIDGET_BOTTOM_MARGIN);
    }

    private static ResourceLocation[] createBackgroundFrames() {
        ResourceLocation[] frames = new ResourceLocation[FRAME_COUNT];
        for (int i = 0; i < FRAME_COUNT; ++i) {
            frames[i] = new ResourceLocation("sofmenu",
                    "textures/loading/backgrounds/" + (i + 1) + ".png");
        }
        return frames;
    }

    private static List<ResourceLocation> createPreloadTextures() {
        List<ResourceLocation> textures = new ArrayList<ResourceLocation>(FRAME_COUNT + 2);
        Collections.addAll(textures, BACKGROUND_FRAMES);
        textures.add(LOADING_FRAME);
        textures.add(PERIOD_TEXTURE);
        return Collections.unmodifiableList(textures);
    }

    private static void drawTexture(TextureManager textureManager, ResourceLocation texture,
                                    float x, float y, float width, float height,
                                    float minU, float minV, float maxU, float maxV,
                                    boolean blend) {
        if (blend) {
            GlStateManager.enableBlend();
            GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                    GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                    GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        } else {
            GlStateManager.disableBlend();
        }

        textureManager.bindTexture(texture);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + height, 0.0D).tex(minU, maxV).endVertex();
        buffer.pos(x + width, y + height, 0.0D).tex(maxU, maxV).endVertex();
        buffer.pos(x + width, y, 0.0D).tex(maxU, minV).endVertex();
        buffer.pos(x, y, 0.0D).tex(minU, minV).endVertex();
        tessellator.draw();
    }

}
