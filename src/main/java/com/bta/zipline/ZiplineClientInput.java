package com.bta.zipline;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.entity.player.PlayerLocal;
import net.minecraft.core.entity.player.Player;

@Environment(EnvType.CLIENT)
public final class ZiplineClientInput {
    private ZiplineClientInput() {
    }

    public static float getForward(Player player) {
        if (player instanceof PlayerLocal) {
            PlayerLocal local = (PlayerLocal) player;
            if (local.input != null) {
                return local.input.moveForward;
            }
        }
        return 0.0f;
    }

    public static boolean isJumping(Player player) {
        if (player instanceof PlayerLocal) {
            PlayerLocal local = (PlayerLocal) player;
            if (local.input != null) {
                return local.input.jump;
            }
        }
        return false;
    }
}
