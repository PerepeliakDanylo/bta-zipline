package com.bta.zipline.mixin.client;

import com.bta.zipline.client.ZiplineClientPuller;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(value = Minecraft.class, remap = false)
public abstract class MinecraftTickMixin {

    @Inject(method = "runTick", at = @At("TAIL"))
    private void btaZipline$onClientTick(CallbackInfo ci) {
        ZiplineClientPuller.tick((Minecraft) (Object) this);
    }
}
