package com.bta.zipline.client;

import com.bta.zipline.ZiplineMod;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;

@Environment(EnvType.CLIENT)
public final class ClientPulleyTracker {
    private static final int HAND_NONE = 0;
    private static final int HAND_MAIN = 1;
    private static final int HAND_OFF = 2;

    private static int activeTrolleyId = -1;
    private static int virtualHand = HAND_NONE;
    private static int trackedMainSlot = -1;
    private static int trackedItemId = -1;

    private ClientPulleyTracker() {
    }

    public static void tick(Player player) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || player != mc.thePlayer) {
            return;
        }
        if (player == null || !(player.vehicle instanceof EntityZiplineTrolley)) {
            reset();
            return;
        }
        EntityZiplineTrolley trolley = (EntityZiplineTrolley) player.vehicle;
        if (!trolley.isUsingPulley() || player.gamemode == null || player.gamemode.consumeBlocks()) {
            reset();
            return;
        }

        int origin = trolley.getPulleyOriginSlotSynced();
        if (origin == -1) {
            reset();
            return;
        }

        int expectedId = expectedPulleyItemId(trolley);
        if (trolley.id != activeTrolleyId) {
            activeTrolleyId = trolley.id;
            trackedItemId = expectedId;
            if (origin == -2) {
                virtualHand = HAND_OFF;
                trackedMainSlot = -1;
            } else {
                virtualHand = HAND_MAIN;
                trackedMainSlot = origin;
            }
        }

        if (player.inventory == null) {
            return;
        }

        ItemStack main = player.getHeldItem();
        ItemStack off = ZiplineHandsCompat.getOffhandItem(player);
        int curSlot = player.inventory.getCurrentItemIndex();

        // Detect Better With Hands hand swaps (F) between mainhand slot and offhand
        if (virtualHand == HAND_MAIN && curSlot == trackedMainSlot) {
            boolean mainStill = main != null && main.itemID == trackedItemId;
            boolean offNow = off != null && off.itemID == trackedItemId;
            if (!mainStill && offNow) {
                virtualHand = HAND_OFF;
            }
        } else if (virtualHand == HAND_OFF) {
            boolean offStill = off != null && off.itemID == trackedItemId;
            boolean mainNow = main != null && main.itemID == trackedItemId;
            if (!offStill && mainNow) {
                virtualHand = HAND_MAIN;
                trackedMainSlot = curSlot;
            }
        }

    }

    public static void reset() {
        activeTrolleyId = -1;
        virtualHand = HAND_NONE;
        trackedMainSlot = -1;
        trackedItemId = -1;
    }

    private static int expectedPulleyItemId(EntityZiplineTrolley trolley) {
        if (trolley.isReinforced()) {
            return trolley.isDoubleCarrier()
                ? ZiplineMod.ZIPLINE_PULLEY_DOUBLE_REINFORCED.id
                : ZiplineMod.ZIPLINE_PULLEY_REINFORCED.id;
        }
        return trolley.isDoubleCarrier()
            ? ZiplineMod.ZIPLINE_PULLEY_DOUBLE.id
            : ZiplineMod.ZIPLINE_PULLEY.id;
    }

    public static boolean isMainHandSuppressed(Player player) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || player == null || player != mc.thePlayer) {
            return false;
        }
        tickIfNeeded(player);
        if (activeTrolleyId == -1 || player.inventory == null) {
            return false;
        }
        return virtualHand == HAND_MAIN && player.inventory.getCurrentItemIndex() == trackedMainSlot;
    }

    public static boolean isOffhandSuppressed(Player player) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || player == null || player != mc.thePlayer) {
            return false;
        }
        tickIfNeeded(player);
        return activeTrolleyId != -1 && virtualHand == HAND_OFF;
    }

    public static boolean shouldHideFirstPersonStack(Player player, ItemStack renderedStack) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || player == null || player != mc.thePlayer) {
            return false;
        }
        tickIfNeeded(player);
        if (activeTrolleyId == -1 || renderedStack == null || player == null || player.gamemode == null || player.gamemode.consumeBlocks()) {
            return false;
        }
        if (renderedStack.itemID != trackedItemId) {
            return false;
        }
        ItemStack main = player.getHeldItem();
        ItemStack off = ZiplineHandsCompat.getOffhandItem(player);
        int curSlot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;

        if (renderedStack == main) {
            return virtualHand == HAND_MAIN && curSlot == trackedMainSlot;
        }
        if (renderedStack == off) {
            return virtualHand == HAND_OFF;
        }
        // Any cached copy (e.g. Better With Hands lastRenderedOffhand or mainhand unequip ghost):
        // allow only if the player is actively holding a DIFFERENT (spare) pulley in another slot!
        if (main != null && main.itemID == trackedItemId && (virtualHand != HAND_MAIN || curSlot != trackedMainSlot)) {
            return false;
        }
        if (off != null && off.itemID == trackedItemId && virtualHand != HAND_OFF) {
            return false;
        }
        return true;
    }

    private static void tickIfNeeded(Player player) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc == null || player == null || player != mc.thePlayer) {
            return;
        }
        if (!(player.vehicle instanceof EntityZiplineTrolley)) {
            reset();
            return;
        }
        EntityZiplineTrolley t = (EntityZiplineTrolley) player.vehicle;
        if (t.id != activeTrolleyId) {
            tick(player);
        }
    }
}
