package com.bta.zipline.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.input.InputDevice;
import net.minecraft.client.option.KeyBinding;
import org.lwjgl.input.Keyboard;

@Environment(EnvType.CLIENT)
public final class ZiplineKeybinds {
    public static KeyBinding keyPull;

    private ZiplineKeybinds() {
    }

    public static KeyBinding getOrCreatePullKey() {
        if (keyPull == null) {
            keyPull = new KeyBinding("key.bta_zipline.pull").setDefault(InputDevice.keyboard, Keyboard.KEY_B);
        }
        return keyPull;
    }
}
