package org.sawiq.safecrystal.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Client-only messages: above the hotbar, or a line in our own chat that the server never sees. */
public final class Chat {
    private Chat() {
    }

    public static void actionBar(Player player, Component message) {
        //? if >=26.1 {
        if (player instanceof net.minecraft.client.player.LocalPlayer local) {
            local.sendOverlayMessage(message);
        }
        //?} else {
        /*player.displayClientMessage(message, true);
        *///?}
    }

    public static void local(Component message) {
        Minecraft client = Minecraft.getInstance();
        //? if >=26.1 {
        if (client.player != null) {
            client.player.sendSystemMessage(message);
        }
        //?} else {
        /*client.gui.getChat().addMessage(message);
        *///?}
    }
}
