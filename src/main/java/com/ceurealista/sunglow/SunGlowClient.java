package com.ceurealista.sunglow;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class SunGlowClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("sunglow");

    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        SunGlowConfig.load();

        // Sem tecla padrao: o jogador atribui em Controles > Sun Glow.
        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.sunglow.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_UNKNOWN, "key.category.sunglow"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                SunGlowConfig c = SunGlowConfig.get();
                c.enabled = !c.enabled;
                SunGlowConfig.save();
                if (client.player != null) {
                    client.player.sendMessage(Text.translatable(c.enabled ? "message.sunglow.on" : "message.sunglow.off"), true);
                }
            }
        });
    }
}
