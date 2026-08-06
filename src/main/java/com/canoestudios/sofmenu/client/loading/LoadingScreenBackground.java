package com.canoestudios.sofmenu.client.loading;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.awt.image.ConvolveOp;
import java.awt.image.Kernel;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/**
 * Draws the supplied loading-screen artwork.
 *
 * <p>The numbered images are shown as a looped background animation. The
 * loading status itself is drawn as text by the loading screens, so no extra
 * loading-frame or progress-fill image is placed over the background.</p>
 */
@SideOnly(Side.CLIENT)
public final class LoadingScreenBackground {

    private static final int FRAME_COUNT = 34;
    /** How long a frame remains sharp before the next slide starts. */
    private static final int FRAME_HOLD_MILLIS = 5000;
    /** Duration of the blurry cross-fade between two slides. */
    private static final int TRANSITION_MILLIS = 1400;
    private static final int DOT_ANIMATION_MILLIS = 350;
    private static final int BLURRED_TEXTURE_WIDTH = 160;
    private static final int BLURRED_TEXTURE_HEIGHT = 90;

    private static final ResourceLocation[] BACKGROUND_FRAMES = createBackgroundFrames();
    private static final List<ResourceLocation> PRELOAD_TEXTURES = createPreloadTextures();
    private static final Map<Integer, ResourceLocation> BLURRED_TEXTURES =
            new HashMap<Integer, ResourceLocation>();
    private static final boolean[] BLUR_GENERATION_FAILED = new boolean[FRAME_COUNT];
    private static int nextBlurredFrameToPreload;

    private LoadingScreenBackground() {
    }

    public static void render(Minecraft minecraft, int width, int height, int progress) {
        TextureManager textureManager = minecraft.getTextureManager();
        GlStateManager.disableLighting();
        GlStateManager.disableFog();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        long slideDuration = FRAME_HOLD_MILLIS + TRANSITION_MILLIS;
        long animationTime = Minecraft.getSystemTime();
        int frame = (int) ((animationTime / slideDuration) % FRAME_COUNT);
        long slideTime = animationTime % slideDuration;

        if (slideTime < FRAME_HOLD_MILLIS) {
            drawTexture(textureManager, BACKGROUND_FRAMES[frame], 0.0F, 0.0F, width, height, 1.0F);
        } else {
            int nextFrame = (frame + 1) % FRAME_COUNT;
            float transition = (float) (slideTime - FRAME_HOLD_MILLIS) / (float) TRANSITION_MILLIS;
            transition = smoothStep(transition);
            float blurAmount = (float) Math.sin(Math.PI * transition);

            ResourceLocation currentBlur = getBlurredTexture(minecraft, frame);
            ResourceLocation nextBlur = getBlurredTexture(minecraft, nextFrame);

            // The two sharp images are cross-faded, while their blurred copies
            // take over in the middle of the transition. This makes the slide
            // soften before the next image becomes sharp again.
            drawTexture(textureManager, BACKGROUND_FRAMES[frame], 0.0F, 0.0F, width, height,
                    1.0F - transition);
            drawTexture(textureManager, currentBlur == null ? BACKGROUND_FRAMES[frame] : currentBlur,
                    0.0F, 0.0F, width, height, (1.0F - transition) * blurAmount);
            drawTexture(textureManager, BACKGROUND_FRAMES[nextFrame], 0.0F, 0.0F, width, height,
                    transition);
            drawTexture(textureManager, nextBlur == null ? BACKGROUND_FRAMES[nextFrame] : nextBlur,
                    0.0F, 0.0F, width, height, transition * blurAmount);
        }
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

    /**
     * Builds one low-resolution blurred copy per client tick. Generating the
     * copies ahead of the transition prevents an image decode from stalling
     * the loading screen right when the slide changes.
     */
    public static void preloadNextBlurredFrame(Minecraft minecraft) {
        int frame = nextBlurredFrameToPreload;
        nextBlurredFrameToPreload = (nextBlurredFrameToPreload + 1) % FRAME_COUNT;
        if (!BLURRED_TEXTURES.containsKey(frame) && !BLUR_GENERATION_FAILED[frame]) {
            createBlurredTexture(minecraft, frame);
        }
    }

    private static ResourceLocation getBlurredTexture(Minecraft minecraft, int frame) {
        ResourceLocation texture = BLURRED_TEXTURES.get(frame);
        if (texture == null && !BLUR_GENERATION_FAILED[frame]) {
            texture = createBlurredTexture(minecraft, frame);
        }
        return texture;
    }

    private static ResourceLocation createBlurredTexture(Minecraft minecraft, int frame) {
        InputStream inputStream = null;
        try {
            inputStream = minecraft.getResourceManager().getResource(BACKGROUND_FRAMES[frame]).getInputStream();
            BufferedImage source = ImageIO.read(inputStream);
            if (source == null) {
                throw new IOException("Image data is empty");
            }

            BufferedImage reduced = new BufferedImage(BLURRED_TEXTURE_WIDTH, BLURRED_TEXTURE_HEIGHT,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D graphics = reduced.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED);
            graphics.drawImage(source, 0, 0, BLURRED_TEXTURE_WIDTH, BLURRED_TEXTURE_HEIGHT, null);
            graphics.dispose();

            // A small Gaussian kernel plus the downsample makes the blur soft
            // without requiring a GLSL shader (which is not safe in every
            // 1.12.2 loading context).
            float[] gaussian = new float[] {
                    1.0F, 4.0F, 6.0F, 4.0F, 1.0F,
                    4.0F, 16.0F, 24.0F, 16.0F, 4.0F,
                    6.0F, 24.0F, 36.0F, 24.0F, 6.0F,
                    4.0F, 16.0F, 24.0F, 16.0F, 4.0F,
                    1.0F, 4.0F, 6.0F, 4.0F, 1.0F
            };
            for (int i = 0; i < gaussian.length; ++i) {
                gaussian[i] /= 256.0F;
            }
            BufferedImage blurred = new BufferedImage(BLURRED_TEXTURE_WIDTH, BLURRED_TEXTURE_HEIGHT,
                    BufferedImage.TYPE_INT_ARGB);
            new ConvolveOp(new Kernel(5, 5, gaussian), ConvolveOp.EDGE_NO_OP, null)
                    .filter(reduced, blurred);

            TextureManager textureManager = minecraft.getTextureManager();
            ResourceLocation dynamicTexture = textureManager.getDynamicTextureLocation(
                    "sofmenu_loading_blur_" + frame, new DynamicTexture(blurred));
            textureManager.bindTexture(dynamicTexture);
            // DynamicTexture defaults to nearest filtering; linear filtering
            // is important when the small blurred copy is enlarged to full screen.
            GlStateManager.glTexParameteri(3553, 10241, 9729);
            GlStateManager.glTexParameteri(3553, 10240, 9729);
            BLURRED_TEXTURES.put(frame, dynamicTexture);
            return dynamicTexture;
        } catch (IOException | RuntimeException exception) {
            BLUR_GENERATION_FAILED[frame] = true;
            return null;
        } finally {
            if (inputStream != null) {
                try {
                    inputStream.close();
                } catch (IOException ignored) {
                    // The generated copy is optional; the sharp source remains usable.
                }
            }
        }
    }

    private static float smoothStep(float value) {
        value = Math.max(0.0F, Math.min(1.0F, value));
        return value * value * (3.0F - 2.0F * value);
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
        List<ResourceLocation> textures = new ArrayList<ResourceLocation>(FRAME_COUNT);
        Collections.addAll(textures, BACKGROUND_FRAMES);
        return Collections.unmodifiableList(textures);
    }

    private static void drawTexture(TextureManager textureManager, ResourceLocation texture,
                                    float x, float y, float width, float height, float alpha) {
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);

        textureManager.bindTexture(texture);
        GlStateManager.color(1.0F, 1.0F, 1.0F, alpha);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX);
        buffer.pos(x, y + height, 0.0D).tex(0.0D, 1.0D).endVertex();
        buffer.pos(x + width, y + height, 0.0D).tex(1.0D, 1.0D).endVertex();
        buffer.pos(x + width, y, 0.0D).tex(1.0D, 0.0D).endVertex();
        buffer.pos(x, y, 0.0D).tex(0.0D, 0.0D).endVertex();
        tessellator.draw();
    }

}
