package com.bta.zipline;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

import java.lang.reflect.Method;

public final class ZiplineOffhandHelper {
    public static final class HandPick {
        public final ItemStack stack;
        public final boolean fromOffhand;

        public HandPick(ItemStack stack, boolean fromOffhand) {
            this.stack = stack;
            this.fromOffhand = fromOffhand;
        }
    }

    private static boolean lookupAttempted = false;
    private static Method mGetOffhand = null;
    private static Method mSetOffhand = null;
    private static Method mGetSwapPriority = null;
    private static Method mGetUseWhenEmpty = null;
    private static Method mClientOffhandPrioritized = null;

    private ZiplineOffhandHelper() {
    }

    private static void ensureInit() {
        if (lookupAttempted) {
            return;
        }
        lookupAttempted = true;
        try {
            Class<?> offhandCls = Class.forName("com.sajmonoriginal.betterwithhands.util.OffhandCapable");
            mGetOffhand = offhandCls.getMethod("betterWithHands$getOffhandItem");
            mSetOffhand = offhandCls.getMethod("betterWithHands$setOffhandItem", ItemStack.class);
            mGetSwapPriority = offhandCls.getMethod("betterWithHands$getSwapPriority");
            mGetUseWhenEmpty = offhandCls.getMethod("betterWithHands$getUseWhenEmpty");
        } catch (Throwable ignored) {
            mGetOffhand = null;
            mSetOffhand = null;
            mGetSwapPriority = null;
            mGetUseWhenEmpty = null;
        }
        if (FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            try {
                Class<?> compatCls = Class.forName("com.bta.zipline.client.ZiplineHandsCompat");
                mClientOffhandPrioritized = compatCls.getMethod("isOffhandPrioritizedClient", Player.class);
            } catch (Throwable ignored) {
                mClientOffhandPrioritized = null;
            }
        }
    }

    public static ItemStack getOffhandItem(Player player) {
        if (player == null || player.inventory == null) {
            return null;
        }
        ensureInit();
        if (mGetOffhand == null) {
            return null;
        }
        try {
            Object res = mGetOffhand.invoke(player.inventory);
            return (res instanceof ItemStack) ? (ItemStack) res : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean setOffhandItem(Player player, ItemStack stack) {
        if (player == null || player.inventory == null) {
            return false;
        }
        ensureInit();
        if (mSetOffhand == null) {
            return false;
        }
        try {
            mSetOffhand.invoke(player.inventory, stack);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isOffhandPrioritized(Player player) {
        if (player == null || player.inventory == null) {
            return false;
        }
        ensureInit();
        ItemStack off = getOffhandItem(player);
        if (off == null || off.stackSize <= 0) {
            return false;
        }

        if (mClientOffhandPrioritized != null) {
            try {
                Object res = mClientOffhandPrioritized.invoke(null, player);
                if (res instanceof Boolean) {
                    return (Boolean) res;
                }
            } catch (Throwable ignored) {
            }
        }

        if (mGetSwapPriority == null || mGetUseWhenEmpty == null) {
            return false;
        }
        try {
            boolean swap = Boolean.TRUE.equals(mGetSwapPriority.invoke(player.inventory));
            if (swap) {
                return true;
            }
            boolean useWhenEmpty = Boolean.TRUE.equals(mGetUseWhenEmpty.invoke(player.inventory));
            ItemStack main = player.getHeldItem();
            return useWhenEmpty && (main == null || main.stackSize <= 0);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static HandPick getActiveHandItem(Player player) {
        if (player == null) {
            return new HandPick(null, false);
        }
        ItemStack off = getOffhandItem(player);
        if (off != null && off.stackSize > 0 && isOffhandPrioritized(player)) {
            return new HandPick(off, true);
        }
        return new HandPick(player.getHeldItem(), false);
    }

    public static void clearHandSlot(Player player, boolean fromOffhand, int mainSlotIndex) {
        if (player == null || player.inventory == null) {
            return;
        }
        if (fromOffhand) {
            setOffhandItem(player, null);
        } else if (mainSlotIndex >= 0 && mainSlotIndex < player.inventory.mainInventory.length) {
            player.inventory.setItem(mainSlotIndex, null);
        } else {
            player.inventory.setItem(player.inventory.getCurrentItemIndex(), null);
        }
    }

    public static boolean restoreToOriginSlot(Player player, ItemStack stack, boolean fromOffhand, int mainSlotIndex) {
        if (stack == null || stack.stackSize <= 0) {
            return true;
        }
        if (player == null || player.inventory == null || player.removed) {
            return false;
        }

        if (fromOffhand && getOffhandItem(player) == null && setOffhandItem(player, stack)) {
            return true;
        }

        if (!fromOffhand && mainSlotIndex >= 0 && mainSlotIndex < player.inventory.mainInventory.length
                && player.inventory.mainInventory[mainSlotIndex] == null) {
            player.inventory.setItem(mainSlotIndex, stack);
            return true;
        }

        player.inventory.insertItem(stack, false);
        if (stack.stackSize <= 0) {
            return true;
        }

        if (getOffhandItem(player) == null && setOffhandItem(player, stack)) {
            return true;
        }

        player.dropPlayerItem(stack);
        return false;
    }

    public static boolean giveToInventoryOrOffhand(Player player, ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return true;
        }
        if (player == null || player.inventory == null || player.removed) {
            return false;
        }
        player.inventory.insertItem(stack, false);
        if (stack.stackSize <= 0) {
            return true;
        }
        if (getOffhandItem(player) == null && setOffhandItem(player, stack)) {
            return true;
        }
        return false;
    }
}
