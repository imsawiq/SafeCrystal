package org.sawiq.safecrystal;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.sawiq.safecrystal.compat.Chat;
import org.sawiq.safecrystal.compat.FabricKeys;
import org.sawiq.safecrystal.compat.KeyMappings;
import org.sawiq.safecrystal.config.ConfigStore;
import org.sawiq.safecrystal.config.SafeCrystalConfig;
import org.sawiq.safecrystal.guard.CrystalGuard;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SafeCrystalClient implements ClientModInitializer {
    public static final String MOD_ID = "safecrystal";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    private static final CrystalGuard GUARD = new CrystalGuard();
    private static ConfigStore configStore;

    @Override
    public void onInitializeClient() {
        configStore = new ConfigStore(FabricLoader.getInstance().getConfigDir());
        configStore.onChange(GUARD::updateValuables);
        configStore.load();

        KeyMapping toggleKey = FabricKeys.register("key.safecrystal.toggle", KeyMappings.UNBOUND, MOD_ID);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            GUARD.tick(client, config());
            while (toggleKey.consumeClick()) {
                toggleEnabled(client);
            }
        });
    }

    public static ConfigStore configStore() {
        return configStore;
    }

    public static boolean isDangerous(Level level, BlockPos crystalPos) {
        return GUARD.isDangerous(level, crystalPos, config());
    }

    public static void notifyBlocked(Player player) {
        Chat.actionBar(player, Component.translatable("message.safecrystal.blocked").withStyle(ChatFormatting.GOLD));
    }

    public static void showEnabledState(Player player, boolean enabled) {
        Chat.actionBar(player,
                Component.translatable(enabled ? "message.safecrystal.enabled" : "message.safecrystal.disabled")
                        .withStyle(enabled ? ChatFormatting.GREEN : ChatFormatting.RED));
    }

    private static SafeCrystalConfig config() {
        return configStore.get();
    }

    private static void toggleEnabled(Minecraft client) {
        SafeCrystalConfig config = config();
        config.enabled = !config.enabled;
        configStore.save();
        if (client.player != null) {
            showEnabledState(client.player, config.enabled);
        }
    }
}
