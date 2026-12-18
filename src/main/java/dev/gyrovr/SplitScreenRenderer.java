package dev.gyrovr;

import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.*;
import net.minecraft.client.util.Window;
import net.minecraft.client.gui.DrawContext;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;

public final class SplitScreenRenderer {
    private static boolean enabled = false;
    private static int sizeLevel = 3;
    private static int copiedTexture = -1;
    private static int textureWidth = -1;
    private static int textureHeight = -1;
    private static final float[] SIZE_FACTORS = {0.55f, 0.65f, 0.75f, 0.85f, 0.95f};

    static {
        HudRenderCallback.EVENT.register(SplitScreenRenderer::render);
    }

    private SplitScreenRenderer() {}

    public static boolean toggle() {
        setEnabled(!enabled);
        return enabled;
    }

    public static void setEnabled(boolean value) {
        enabled = value;
    }

    public static boolean isEnabled() {
        return enabled;
    }

    public static int getSizeLevel() {
        return sizeLevel;
    }

    public static void setSizeLevel(int value) {
        sizeLevel = Math.max(0, Math.min(SIZE_FACTORS.length - 1, value));
    }

    public static int cycleSize() {
        sizeLevel = (sizeLevel + 1) % SIZE_FACTORS.length;
        return sizeLevel;
    }

    public static int getSizePercent() {
        return Math.round(SIZE_FACTORS[sizeLevel] * 100);
    }

    private static void render(DrawContext context, float tickDelta) {
        if (!enabled) return;

        MinecraftClient client = MinecraftClient.getInstance();
        Framebuffer framebuffer = client.getFramebuffer();
        Window window = client.getWindow();

        int fbWidth = framebuffer.textureWidth;
        int fbHeight = framebuffer.textureHeight;
        if (fbWidth <= 0 || fbHeight <= 0) return;

        RenderSystem.assertOnRenderThread();

        if (copiedTexture == -1) {
            copiedTexture = GL11.glGenTextures();
        }

        GL11.glBindTexture(GL11.GL_TEXTURE_2D, copiedTexture);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_CLAMP);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_CLAMP);

        if (textureWidth != fbWidth || textureHeight != fbHeight) {
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8,
                    fbWidth, fbHeight, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (java.nio.ByteBuffer) null);
            textureWidth = fbWidth;
            textureHeight = fbHeight;
        }

        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, fbWidth, fbHeight);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);

        int screenWidth = window.getScaledWidth();
        int screenHeight = window.getScaledHeight();

        // The black canvas creates the empty space around the two separate VR viewports.
        context.fill(0, 0, screenWidth, screenHeight, 0xFF000000);
        context.draw();

        int halfWidth = screenWidth / 2;
        int maxSquare = Math.max(1, Math.min(halfWidth - 12, screenHeight - 12));
        int squareSize = Math.max(1, Math.round(maxSquare * SIZE_FACTORS[sizeLevel]));
        int centerY = screenHeight / 2;
        int leftCenterX = halfWidth / 2;
        int rightCenterX = halfWidth + (screenWidth - halfWidth) / 2;

        drawPanel(context, leftCenterX - squareSize / 2, centerY - squareSize / 2,
                squareSize, fbWidth, fbHeight);
        drawPanel(context, rightCenterX - squareSize / 2, centerY - squareSize / 2,
                squareSize, fbWidth, fbHeight);
    }

    private static void drawPanel(DrawContext context, int x, int y, int size,
                                  int fbWidth, int fbHeight) {
        int border = Math.max(2, size / 45);
        int right = x + size;
        int bottom = y + size;

        // Layered bevel gives each square a raised, slightly convex-looking edge.
        context.fill(x - border, y - border, right + border, bottom + border, 0xFF555555);
        context.fill(x - border, y - border, right + border, y + 1, 0xFFB0B0B0);
        context.fill(x - border, y - border, x + 1, bottom + border, 0xFF858585);
        context.fill(x - border, bottom - 1, right + border, bottom + border, 0xFF151515);
        context.fill(right - 1, y - border, right + border, bottom + border, 0xFF151515);
        context.draw();

        float u0 = 0.0f, u1 = 1.0f, v0 = 0.0f, v1 = 1.0f;
        if (fbWidth > fbHeight) {
            float visibleU = (float) fbHeight / (float) fbWidth;
            u0 = (1.0f - visibleU) * 0.5f;
            u1 = u0 + visibleU;
        } else if (fbHeight > fbWidth) {
            float visibleV = (float) fbWidth / (float) fbHeight;
            v0 = (1.0f - visibleV) * 0.5f;
            v1 = v0 + visibleV;
        }

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, copiedTexture);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);

        // Render a curved grid instead of a flat quad. This applies barrel
        // pre-distortion so the image looks natural when viewed through VR lenses.
        final int segments = 40;
        final float distortion = 0.22f;
        for (int row = 0; row < segments; row++) {
            float ny0 = -1.0f + 2.0f * row / segments;
            float ny1 = -1.0f + 2.0f * (row + 1) / segments;
            for (int col = 0; col < segments; col++) {
                float nx0 = -1.0f + 2.0f * col / segments;
                float nx1 = -1.0f + 2.0f * (col + 1) / segments;

                float[] p0 = distort(nx0, ny0, distortion);
                float[] p1 = distort(nx1, ny0, distortion);
                float[] p2 = distort(nx1, ny1, distortion);
                float[] p3 = distort(nx0, ny1, distortion);

                // Leave pixels outside the lens circle black instead of stretching edges.
                if (!insideLens(p0) || !insideLens(p1)
                        || !insideLens(p2) || !insideLens(p3)) {
                    continue;
                }

                float px0 = x + (nx0 + 1.0f) * 0.5f * size;
                float px1 = x + (nx1 + 1.0f) * 0.5f * size;
                float py0 = y + (1.0f - (ny0 + 1.0f) * 0.5f) * size;
                float py1 = y + (1.0f - (ny1 + 1.0f) * 0.5f) * size;

                float tu0 = u0 + (p0[0] + 1.0f) * 0.5f * (u1 - u0);
                float tv0 = v0 + (p0[1] + 1.0f) * 0.5f * (v1 - v0);
                float tu1 = u0 + (p1[0] + 1.0f) * 0.5f * (u1 - u0);
                float tv1 = v0 + (p1[1] + 1.0f) * 0.5f * (v1 - v0);
                float tu2 = u0 + (p2[0] + 1.0f) * 0.5f * (u1 - u0);
                float tv2 = v0 + (p2[1] + 1.0f) * 0.5f * (v1 - v0);
                float tu3 = u0 + (p3[0] + 1.0f) * 0.5f * (u1 - u0);
                float tv3 = v0 + (p3[1] + 1.0f) * 0.5f * (v1 - v0);

                buffer.vertex(matrix, px0, py0, 0).texture(tu0, tv0).next();
                buffer.vertex(matrix, px1, py0, 0).texture(tu1, tv1).next();
                buffer.vertex(matrix, px1, py1, 0).texture(tu2, tv2).next();
                buffer.vertex(matrix, px0, py1, 0).texture(tu3, tv3).next();
            }
        }
        BufferRenderer.drawWithGlobalProgram(buffer.end());

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
    private static float[] distort(float x, float y, float strength) {
        float radiusSquared = x * x + y * y;
        float factor = 1.0f + strength * radiusSquared;
        return new float[]{x * factor, y * factor};
    }

    private static boolean insideLens(float[] point) {
        return point[0] >= -1.0f && point[0] <= 1.0f
                && point[1] >= -1.0f && point[1] <= 1.0f;
    }

}
