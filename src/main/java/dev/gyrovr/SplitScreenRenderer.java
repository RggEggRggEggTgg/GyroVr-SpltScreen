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
    private static int copiedTexture = -1;
    private static int textureWidth = -1;
    private static int textureHeight = -1;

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
        int halfWidth = screenWidth / 2;

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(GameRenderer::getPositionTexProgram);
        RenderSystem.setShaderTexture(0, copiedTexture);

        Matrix4f matrix = context.getMatrices().peek().getPositionMatrix();
        drawEye(matrix, 0, 0, halfWidth, screenHeight);
        drawEye(matrix, halfWidth, 0, screenWidth, screenHeight);

        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    private static void drawEye(Matrix4f matrix, int left, int top, int right, int bottom) {
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_TEXTURE);
        buffer.vertex(matrix, left, bottom, 0).texture(0.0f, 0.0f).next();
        buffer.vertex(matrix, right, bottom, 0).texture(1.0f, 0.0f).next();
        buffer.vertex(matrix, right, top, 0).texture(1.0f, 1.0f).next();
        buffer.vertex(matrix, left, top, 0).texture(0.0f, 1.0f).next();
        BufferRenderer.drawWithGlobalProgram(buffer.end());
    }
}
