package com.bta.zipline;

import net.minecraft.core.entity.player.Player;
import net.minecraft.core.lang.I18n;

public final class ZiplineChat {
    private ZiplineChat() {
    }

    public static void sendTranslated(Player player, String key) {
        if (player != null && ZiplineConfig.chatMessages) {
            player.sendTranslatedChatMessage(key);
        }
    }

    public static void sendFormatted(Player player, String key, Object... args) {
        if (player != null && ZiplineConfig.chatMessages) {
            player.sendMessage(I18n.getInstance().translateKeyAndFormat(key, args));
        }
    }
}
