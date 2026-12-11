package com.ceurealista.sunglow;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Configuracao em config/sunglow.json. */
public class SunGlowConfig {
    public boolean enabled = true;
    public float intensity = 1.0f;
    public boolean halo = true;
    public boolean rays = true;
    public boolean flare = true;
    public float haloScale = 1.0f;
    public float raysScale = 1.0f;
    public float flareScale = 1.0f;
    /** Se true, reduz os efeitos quando um shader pack (Iris) esta ativo, para nao duplicar o sol. */
    public boolean shaderCompat = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static SunGlowConfig instance = new SunGlowConfig();

    public static SunGlowConfig get() {
        return instance;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("sunglow.json");
    }

    public static void load() {
        try {
            Path p = path();
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) {
                    SunGlowConfig c = GSON.fromJson(r, SunGlowConfig.class);
                    if (c != null) instance = c;
                }
            }
            instance.clamp();
            save();
        } catch (Exception e) {
            SunGlowClient.LOGGER.warn("Nao foi possivel ler sunglow.json, usando padroes", e);
        }
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(path())) {
            GSON.toJson(instance, w);
        } catch (Exception e) {
            SunGlowClient.LOGGER.warn("Nao foi possivel salvar sunglow.json", e);
        }
    }

    private void clamp() {
        intensity = Math.max(0f, Math.min(2f, intensity));
        haloScale = Math.max(0.2f, Math.min(3f, haloScale));
        raysScale = Math.max(0.2f, Math.min(3f, raysScale));
        flareScale = Math.max(0.2f, Math.min(3f, flareScale));
    }
}
