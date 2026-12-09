package com.bta.zipline.mixin.client;

import com.bta.zipline.client.ZiplineKeybinds;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.option.GameSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.io.File;

@Environment(EnvType.CLIENT)
@Mixin(value = GameSettings.class, remap = false)
public abstract class GameSettingsMixin {

    @Inject(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/option/GameSettings;loadOptions()V")
    )
    private void btaZipline$registerKeybindsBeforeLoad(Minecraft mc, File optionsFile, CallbackInfo ci) {
        ZiplineKeybinds.getOrCreatePullKey();
    }
}
