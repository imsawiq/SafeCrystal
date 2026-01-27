package org.sawiq;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class SafeCrystalClient implements ClientModInitializer {
    public static final String MOD_ID = "safecrystal";

    private static KeyBinding toggleKey;

    @Override
    public void onInitializeClient() {
        SafeCrystalConfigManager.load();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.safecrystal.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyBinding.Category.create(Identifier.of(MOD_ID, "keybinds"))
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            SafeCrystalLogic.clientTick(client);
            while (toggleKey.wasPressed()) {
                toggleEnabled(client);
            }
        });
    }

    public static void toggleEnabled(MinecraftClient client) {
        SafeCrystalConfig config = SafeCrystalConfigManager.get();
        config.enabled = !config.enabled;
        SafeCrystalConfigManager.save();

        if (client != null && client.player != null) {
            Text msg = Text.translatable(config.enabled ? "message.safecrystal.enabled" : "message.safecrystal.disabled")
                    .formatted(config.enabled ? Formatting.GREEN : Formatting.RED);
            client.player.sendMessage(msg, true);
        }
    }
}
