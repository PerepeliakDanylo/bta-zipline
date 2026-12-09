package com.bta.zipline;

import com.bta.zipline.client.ZiplineOptions;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.options.data.OptionsPages;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.client.sound.SoundRepository;
import turniplabs.halplibe.helper.TextureHelper;
import turniplabs.halplibe.util.ClientStartEntrypoint;

@Environment(EnvType.CLIENT)
public class ZiplineClient implements ClientModInitializer, ClientStartEntrypoint {
    @Override
    public void onInitializeClient() {
        SoundRepository.registerNamespace(ZiplineMod.MOD_ID);
        ZiplineMod.localSoundPlayer = (sound, category, volume, pitch) -> {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc != null && mc.sndManager != null) {
                mc.sndManager.playSound(sound, category, volume, pitch);
            }
        };
        ZiplineMod.LOGGER.info("BTA Zipline client sound namespace registered.");
    }

    @Override
    public void beforeClientStart() {
        TextureHelper.initializeAllFiles(ZiplineMod.MOD_ID, TextureRegistry.blockAtlas);
        TextureHelper.initializeAllFiles(ZiplineMod.MOD_ID, TextureRegistry.itemAtlas);
    }

    @Override
    public void afterClientStart() {
        OptionsPages.register(ZiplineOptions.getOrCreatePage());
    }
}
