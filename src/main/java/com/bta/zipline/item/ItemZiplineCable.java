package com.bta.zipline.item;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.world.World;

public class ItemZiplineCable extends Item {
    private static final String KEY_X = "LinkX";
    private static final String KEY_Y = "LinkY";
    private static final String KEY_Z = "LinkZ";
    private static final String KEY_SLOT = "LinkSlot";
    private static final String KEY_DIM = "LinkDim";

    public ItemZiplineCable(String name, String namespaceId, int id) {
        super(name, namespaceId, id);
        setMaxStackSize(16);
    }

    @Override
    public boolean onUseItemOnBlock(ItemStack stack, Player player, World world,
                                    int x, int y, int z, Side side,
                                    double hitX, double hitY) {
        if (player == null) {
            return false;
        }
        if (world.getBlockId(x, y, z) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
            if (!world.isClientSide && player.isSneaking() && hasPendingLink(stack)) {
                clearPendingLink(stack);
                ZiplineChat.sendTranslated(player, "message.bta_zipline.link_cancelled");
                return true;
            }
            return false;
        }

        if (world.isClientSide) {
            return true;
        }

        TileEntity clickedTe = world.getTileEntity(x, y, z);
        if (!(clickedTe instanceof TileEntityZiplineAnchor)) {
            return false;
        }
        TileEntityZiplineAnchor clickedAnchor = (TileEntityZiplineAnchor) clickedTe;

        CompoundTag tag = stack.getData();
        if (tag == null) {
            tag = new CompoundTag();
            stack.setData(tag);
        }

        if (!tag.containsKey(KEY_X)) {
            if (clickedAnchor.getLinkCount() >= clickedAnchor.getEffectiveMaxLinks()) {
                ZiplineChat.sendTranslated(player, "message.bta_zipline.max_links");
                return true;
            }
            int metaA = ZiplineMath.getAnchorMeta(world, x, y, z);
            int prefSlotA = ZiplineConfig.fourSideAnchors ? ZiplineMath.sideToSlot(metaA, side) : -1;
            tag.putInt(KEY_X, x);
            tag.putInt(KEY_Y, y);
            tag.putInt(KEY_Z, z);
            tag.putInt(KEY_SLOT, prefSlotA);
            tag.putInt(KEY_DIM, world.dimension.id);
            float vol = ZiplineConfig.getEffectiveVolume(0.65f);
            if (vol > 0.001f) {
                world.playSoundEffect(
                    null, SoundCategory.WORLD_SOUNDS,
                    x + 0.5, y + 0.5, z + 0.5,
                    "bta_zipline:zipline.attach", vol, 1.15f
                );
            }
            ZiplineChat.sendFormatted(player, "message.bta_zipline.start_anchor", x, y, z);
            return true;
        }

        int sx = tag.getInteger(KEY_X);
        int sy = tag.getInteger(KEY_Y);
        int sz = tag.getInteger(KEY_Z);
        int savedSlotA = tag.containsKey(KEY_SLOT) ? tag.getInteger(KEY_SLOT) : -1;

        if (tag.containsKey(KEY_DIM) && tag.getInteger(KEY_DIM) != world.dimension.id) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.missing_start");
            return true;
        }

        if (sx == x && sy == y && sz == z) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.link_cancelled");
            return true;
        }

        if (!world.isBlockLoaded(sx, sy, sz) || world.getBlockId(sx, sy, sz) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.missing_start");
            return true;
        }

        TileEntity startTe = world.getTileEntity(sx, sy, sz);
        if (!(startTe instanceof TileEntityZiplineAnchor)) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.missing_start");
            return true;
        }
        TileEntityZiplineAnchor startAnchor = (TileEntityZiplineAnchor) startTe;

        int metaA = ZiplineMath.getAnchorMeta(world, sx, sy, sz);
        int metaB = ZiplineMath.getAnchorMeta(world, x, y, z);
        int slotA = savedSlotA >= 0
            ? savedSlotA
            : (ZiplineConfig.fourSideAnchors ? ZiplineMath.bestSlotForDirection(metaA, x - sx, y - sy, z - sz) : -1);
        int clickedSlotB = ZiplineConfig.fourSideAnchors ? ZiplineMath.sideToSlot(metaB, side) : -1;
        int slotB = clickedSlotB >= 0
            ? clickedSlotB
            : (ZiplineConfig.fourSideAnchors ? ZiplineMath.bestSlotForDirection(metaB, sx - x, sy - y, sz - z) : -1);

        double[] pA = ZiplineMath.attachPoint(world, sx, sy, sz, slotA);
        double[] pB = ZiplineMath.attachPoint(world, x, y, z, slotB);

        double dist = ZiplineMath.distance(pA[0], pA[1], pA[2], pB[0], pB[1], pB[2]);
        if (dist < 2.0) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.too_close");
            return true;
        }
        if (dist > ZiplineConfig.maxCableLength) {
            ZiplineChat.sendFormatted(
                player,
                "message.bta_zipline.too_far",
                (int) Math.round(dist),
                ZiplineConfig.maxCableLength
            );
            return true;
        }

        if (startAnchor.hasLink(x, y, z) || clickedAnchor.hasLink(sx, sy, sz)) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.already_linked");
            return true;
        }

        if (startAnchor.getLinkCount() >= startAnchor.getEffectiveMaxLinks()
                || clickedAnchor.getLinkCount() >= clickedAnchor.getEffectiveMaxLinks()) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.max_links");
            return true;
        }

        startAnchor.addLink(x, y, z, slotA, ZiplineMath.TENSION_NORMAL);
        clickedAnchor.addLink(sx, sy, sz, slotB, ZiplineMath.TENSION_NORMAL);
        world.markBlockNeedsUpdate(sx, sy, sz);
        world.markBlockNeedsUpdate(x, y, z);

        clearPendingLink(stack);
        if (player.gamemode.consumeBlocks()) {
            boolean fromOffhand = (stack == ZiplineOffhandHelper.getOffhandItem(player));
            int mainSlot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;
            stack.stackSize--;
            if (stack.stackSize <= 0) {
                ZiplineOffhandHelper.clearHandSlot(player, fromOffhand, mainSlot);
            }
        }

        float vol = ZiplineConfig.getEffectiveVolume(0.8f);
        if (vol > 0.001f) {
            world.playSoundEffect(
                null, SoundCategory.WORLD_SOUNDS,
                x + 0.5, y + 0.5, z + 0.5,
                "bta_zipline:zipline.link", vol, 1.0f
            );
        }
        if (ZiplineConfig.particlesEnabled) {
            world.spawnParticle("smoke", pA[0], pA[1] + 0.08, pA[2], 0.0, 0.04, 0.0, 0);
            world.spawnParticle("smoke", pB[0], pB[1] + 0.08, pB[2], 0.0, 0.04, 0.0, 0);
        }
        ZiplineChat.sendFormatted(player, "message.bta_zipline.linked", (int) Math.round(dist));
        return true;
    }

    @Override
    public ItemStack onUseItem(ItemStack stack, World world, Player player) {
        if (!world.isClientSide && player != null && player.isSneaking() && hasPendingLink(stack)) {
            clearPendingLink(stack);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.link_cancelled");
        }
        return stack;
    }

    private static boolean hasPendingLink(ItemStack stack) {
        CompoundTag tag = stack.getData();
        return tag != null && tag.containsKey(KEY_X);
    }

    private static void clearPendingLink(ItemStack stack) {
        CompoundTag tag = stack.getData();
        if (tag != null) {
            tag.getValue().remove(KEY_X);
            tag.getValue().remove(KEY_Y);
            tag.getValue().remove(KEY_Z);
            tag.getValue().remove(KEY_SLOT);
            tag.getValue().remove(KEY_DIM);
        }
    }
}
