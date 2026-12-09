package com.bta.zipline.mixin;

import com.bta.zipline.ZiplineMod;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityItem.class)
public abstract class EntityItemMixin {
    @Shadow
    public ItemStack item;

    @Inject(method = "<init>(Lnet/minecraft/core/world/World;DDDLnet/minecraft/core/item/ItemStack;)V", at = @At("RETURN"))
    private void btaZipline$resetMagnetOnDrop(World world, double x, double y, double z, ItemStack stack, CallbackInfo ci) {
        if (this.item != null && this.item.getItem() == ZiplineMod.ZIPLINE_MAGNET && this.item.getMetadata() != 0) {
            this.item.setMetadata(0);
        }
    }
}
