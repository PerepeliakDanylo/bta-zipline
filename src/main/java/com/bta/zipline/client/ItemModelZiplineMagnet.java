package com.bta.zipline.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;

@Environment(EnvType.CLIENT)
public class ItemModelZiplineMagnet extends ItemModelStandard {
    private final IconCoordinate attractIcon;
    private final IconCoordinate repelIcon;

    public ItemModelZiplineMagnet(Item item) {
        super(item, null);
        this.attractIcon = TextureRegistry.getTexture("bta_zipline:item/zipline_magnet");
        this.repelIcon = TextureRegistry.getTexture("bta_zipline:item/zipline_magnet_repel");
        this.icon = this.attractIcon;
    }

    @Override
    public IconCoordinate getIcon(Entity entity, ItemStack itemStack) {
        if (entity instanceof Player && itemStack != null && itemStack.getMetadata() == 1) {
            return this.repelIcon != null ? this.repelIcon : this.attractIcon;
        }
        return this.attractIcon;
    }
}
