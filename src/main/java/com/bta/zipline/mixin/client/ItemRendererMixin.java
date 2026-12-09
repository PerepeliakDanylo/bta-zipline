package com.bta.zipline.mixin.client;

import com.bta.zipline.client.ClientPulleyTracker;
import com.bta.zipline.entity.EntityZiplineTrolley;
import com.bta.zipline.item.ItemZiplinePulley;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.ItemRenderer;
import net.minecraft.client.render.entity.MobRendererPlayer;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Environment(EnvType.CLIENT)
@Mixin(value = ItemRenderer.class, remap = false)
public abstract class ItemRendererMixin {

    @Redirect(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/entity/MobRendererPlayer;drawFirstPersonHand(Lnet/minecraft/core/entity/player/Player;Z)V"
        )
    )
    private void btaZipline$hideEmptyHandWhileRiding(MobRendererPlayer renderer, Player player, boolean isLeft) {
        if (player != null && player.vehicle instanceof EntityZiplineTrolley) {
            return;
        }
        renderer.drawFirstPersonHand(player, isLeft);
    }

    @Redirect(
        method = "renderItemInFirstPerson",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/client/render/item/model/ItemModel;renderItemFirstPerson(Lnet/minecraft/client/render/tessellator/Tessellator;Lnet/minecraft/client/render/ItemRenderer;Lnet/minecraft/core/entity/player/Player;Lnet/minecraft/core/item/ItemStack;F)V"
        )
    )
    private void btaZipline$hideActivePulleyInHand(ItemModel model, Tessellator tessellator, ItemRenderer itemRenderer, Player player, ItemStack stack, float partialTick) {
        if (ClientPulleyTracker.shouldHideFirstPersonStack(player, stack)) {
            return;
        }
        model.renderItemFirstPerson(tessellator, itemRenderer, player, stack, partialTick);
    }
}
