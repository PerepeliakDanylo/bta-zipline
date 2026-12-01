package com.bta.zipline.client;

import io.github.prospector.modmenu.api.ModMenuApi;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.Screen;
import net.minecraft.client.gui.options.ScreenOptions;

import java.util.function.Function;

@Environment(EnvType.CLIENT)
public class ZiplineModMenu implements ModMenuApi {
    @Override
    public Function<Screen, ? extends Screen> getConfigScreenFactory() {
        return parent -> new ScreenOptions(parent, ZiplineOptions.getOrCreatePage());
    }
}
