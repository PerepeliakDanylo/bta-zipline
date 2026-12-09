package com.bta.zipline.item;

import net.minecraft.core.item.Item;

public class ItemCargoBundle extends Item {
    public static final int TYPE_TORCH = 0;
    public static final int TYPE_REDSTONE_TORCH = 1;
    public static final int TYPE_STICK = 2;

    private final int bundleType;

    public ItemCargoBundle(String name, String namespaceId, int id, int bundleType) {
        super(name, namespaceId, id);
        this.bundleType = bundleType;
        setMaxStackSize(16);
    }

    public int getBundleType() {
        return this.bundleType;
    }
}
