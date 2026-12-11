
package com.ceurealista.sunglow;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.client.render.DimensionEffects;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix4f;

/**
 * Camada de brilho solar. Usa a mesma rotacao do sol vanilla.
 * Desenho aditivo, sem escrita de profundidade.
 */
public final class SunGlowRenderer {
    private static final float DIST = 100f;

    private static float sHalo, sRays, sFlare;
    private static long lastNanos;

    private static long shaderCheckAt;
    private static boolean shaderOn;

    private SunGlowRenderer() {}

    public static void render(MatrixStack matrices, float tickDelta, Camera camera) {
        SunGlowConfig cfg = SunGlowConfig.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientWorld world = mc.world;

        if (world == null) return;
        if (world.getDimensionEffects().getSkyType() != DimensionEffects.SkyType.NORMAL) return;
        if (camera.getSubmersionType() != CameraSubmersionType.NONE) return;

        float skyAngle = world.getSkyAngle(tickDelta);
        float e = (float) Math.cos(skyAngle * 2.0 * Math.PI);

        float tHalo = 0f;
        float tRays = 0f;
        float tFlare = 0f;

        if (cfg.enabled) {
            float vis = smooth(-0.10f, 0.04f, e);
            float eC = Math.max(0f, Math.min(1f, e));

            float base = 0.18f + 0.82f * (float) Math.pow(1f - eC, 2.2f);
            float rain = 1f - world.getRainGradient(tickDelta) * 0.85f;
            float i = base * vis * rain * cfg.intensity;

            tHalo = cfg.halo ? i : 0f;
            tRays = cfg.rays ? i * smooth(0.70f, 0.12f, e) : 0f;
            tFlare = cfg.flare ? i * smooth(0.55f, 0.10f, e) : 0f;

            if (cfg.shaderCompat && shaderPackInUse()) {
                tRays = 0f;
                tHalo *= 0.5f;
                tFlare *= 0.6f;
            }
        }

        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f :
                Math.min(0.25f, (now - lastNanos) / 1e9f);
        lastNanos = now;

        float k = 1f - (float) Math.exp(-dt / 0.40f);

        sHalo += (tHalo - sHalo) * k;
        sRays += (tRays - sRays) * k;
        sFlare += (tFlare - sFlare) * k;

        if (sHalo < 0.003f && sRays < 0.003f && sFlare < 0.003f) return;

        SunGlowTextures.ensure();

        float noon = smooth(0.10f, 0.90f, e);
        float r = 1.00f;
        float g = lerp(0.80f, 0.93f, noon);
        float b = lerp(0.42f, 0.78f, noon);

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-90f));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(skyAngle * 360f));

        Matrix4f m = matrices.peek().getPositionMatrix();

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SrcFactor.SRC_ALPHA,
                GlStateManager.DstFactor.ONE,
                GlStateManager.SrcFactor.ONE,
                GlStateManager.DstFactor.ZERO
        );

        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorTexProgram);

        if (sRays >= 0.003f) {
            float s = 140f * cfg.raysScale;
            quad(m, SunGlowTextures.RAYS, s, s, r, g, b,
                    clamp01(0.50f * sRays));
        }

        if (sFlare >= 0.003f) {
            float hx = 170f * cfg.flareScale;
            quad(m, SunGlowTextures.FLARE, hx, hx / 8f, r, g, b,
                    clamp01(0.55f * sFlare));
        }

        if (sHalo >= 0.003f) {
            float s = 70f * cfg.haloScale;
            quad(m, SunGlowTextures.HALO, s, s, r, g, b,
                    clamp01(0.60f * sHalo));
        }

        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();

        matrices.pop();
    }

    private static void quad(
            Matrix4f m,
            Identifier tex,
            float hx,
            float hz,
            float r,
            float g,
            float b,
            float a
    ) {
        RenderSystem.setShaderTexture(0, tex);

        BufferBuilder bb = Tessellator.getInstance().getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR_TEXTURE);

        bb.vertex(m, -hx, DIST, -hz).color(r, g, b, a).texture(0f, 0f).next();
        bb.vertex(m, hx, DIST, -hz).color(r, g, b, a).texture(1f, 0f).next();
        bb.vertex(m, hx, DIST, hz).color(r, g, b, a).texture(1f, 1f).next();
        bb.vertex(m, -hx, DIST, hz).color(r, g, b, a).texture(0f, 1f).next();

        BufferRenderer.drawWithGlobalProgram(bb.end());
    }

    private static boolean shaderPackInUse() {
        long now = System.currentTimeMillis();

        if (now < shaderCheckAt) return shaderOn;

        shaderCheckAt = now + 1000;
        shaderOn = false;

        if (FabricLoader.getInstance().isModLoaded("iris")) {
            try {
                Class<?> c = Class.forName(
                        "net.irisshaders.iris.api.v0.IrisApi"
                );

                Object api = c.getMethod("getInstance").invoke(null);
                shaderOn = (boolean) c.getMethod("isShaderPackInUse").invoke(api);

            } catch (Throwable ignored) {
                shaderOn = false;
            }
        }

        return shaderOn;
    }

    private static float smooth(float a, float b, float x) {
        return SunGlowTextures.smooth(a, b, x);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float clamp01(float v) {
        return Math.max(0f, Math.min(1f, v));
    }
}
