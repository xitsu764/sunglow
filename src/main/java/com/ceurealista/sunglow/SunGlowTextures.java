package com.ceurealista.sunglow;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

/**
 * Texturas geradas proceduralmente (sem arquivos PNG, sem bordas quadradas):
 * todas terminam em alpha 0 antes da borda e usam dithering leve contra banding.
 * Branco + alpha; a cor dourada vem do vertex color.
 */
final class SunGlowTextures {
    static final Identifier HALO = new Identifier("sunglow", "generated/halo");
    static final Identifier RAYS = new Identifier("sunglow", "generated/rays");
    static final Identifier FLARE = new Identifier("sunglow", "generated/flare");

    private static boolean ready;

    private interface Field {
        float at(float x, float y); // x,y em [-1,1]
    }

    static void ensure() {
        if (ready) return;
        ready = true;
        register(HALO, 256, 256, SunGlowTextures::halo);
        register(RAYS, 512, 512, SunGlowTextures::rays);
        register(FLARE, 512, 64, SunGlowTextures::flare);
    }

    private static void register(Identifier id, int w, int h, Field f) {
        NativeImage img = new NativeImage(NativeImage.Format.RGBA, w, h, false);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float nx = (x + 0.5f) / w * 2f - 1f;
                float ny = (y + 0.5f) / h * 2f - 1f;
                float a = f.at(nx, ny);
                a += (fract((float) Math.sin(x * 12.9898 + y * 78.233) * 43758.5453f) - 0.5f) / 255f; // dither
                a = Math.max(0f, Math.min(1f, a));
                int ai = Math.round(a * 255f);
                img.setColor(x, y, (ai << 24) | 0x00FFFFFF); // ABGR
            }
        }
        NativeImageBackedTexture tex = new NativeImageBackedTexture(img);
        MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
        tex.bindTexture();
        tex.setFilter(true, false); // bilinear, sem pixelizacao
    }

    private static float halo(float x, float y) {
        float r = (float) Math.sqrt(x * x + y * y);
        float core = (float) Math.exp(-r * r * 20f) * 0.85f;
        float glow = (float) Math.exp(-r * 4.4f) * 0.55f;
        return (core + glow) * (1f - smooth(0.55f, 1.0f, r));
    }

    private static float rays(float x, float y) {
        float r = (float) Math.sqrt(x * x + y * y);
        if (r >= 1f) return 0f;
        float ang = (float) Math.atan2(y, x);
        float sum = 0f;
        final int n = 20;
        for (int k = 0; k < n; k++) {
            float a0 = fract((float) Math.sin(k * 91.7 + 1.3) * 43758.5453f) * 6.2831855f;
            float w = 0.018f + 0.050f * fract((float) Math.sin(k * 47.3 + 7.1) * 24634.6345f);
            float amp = 0.30f + 0.70f * fract((float) Math.sin(k * 13.9 + 3.7) * 53758.5453f);
            amp *= 0.45f + 0.55f * Math.abs((float) Math.cos(a0)); // favorece raios horizontais
            float d = Math.abs(ang - a0);
            d = Math.min(d, 6.2831855f - d);
            d = Math.min(d, Math.abs(Math.abs(ang - a0) - 3.1415927f)); // espelha: raios passam pelo centro
            sum += amp * (float) Math.exp(-(d / w) * (d / w));
        }
        float radial = (float) Math.exp(-r * 3.0f) * (1f - smooth(0.70f, 1.0f, r));
        float fadeCenter = smooth(0.0f, 0.06f, r); // evita ponto duro no centro
        return Math.min(1f, sum) * radial * fadeCenter * 0.80f;
    }

    private static float flare(float x, float y) {
        float ax = Math.abs(x);
        float ay = Math.abs(y);
        float along = (float) Math.exp(-ax * 3.2f) * (1f - smooth(0.70f, 1.0f, ax));
        along *= 0.35f + 0.65f * (float) Math.exp(-x * x * 40f);
        float thin = (float) Math.exp(-(y * y) / 0.010f);
        float wide = (float) Math.exp(-(y * y) / 0.120f) * 0.15f;
        float edgeY = 1f - smooth(0.60f, 1.0f, ay);
        return (thin + wide) * along * edgeY;
    }

    static float smooth(float a, float b, float x) {
        float t = Math.max(0f, Math.min(1f, (x - a) / (b - a)));
        return t * t * (3f - 2f * t);
    }

    private static float fract(float v) {
        return v - (float) Math.floor(v);
    }
}
