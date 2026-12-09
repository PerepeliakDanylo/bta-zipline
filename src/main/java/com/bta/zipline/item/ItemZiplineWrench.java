package com.bta.zipline.item;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.lang.I18n;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;

import java.util.ArrayList;
import java.util.List;

public class ItemZiplineWrench extends Item {
    public ItemZiplineWrench(String name, String namespaceId, int id) {
        super(name, namespaceId, id);
        setMaxStackSize(1);
        setMaxDamage(128);
    }

    @Override
    public boolean onUseItemOnBlock(ItemStack stack, Player player, World world,
                                    int x, int y, int z, Side side,
                                    double hitX, double hitY) {
        if (player == null || world.getBlockId(x, y, z) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
            return false;
        }
        if (world.isClientSide) {
            return true;
        }

        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof TileEntityZiplineAnchor)) {
            return false;
        }
        TileEntityZiplineAnchor anchor = (TileEntityZiplineAnchor) te;
        if (!anchor.hasAnyLinks()) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.no_links");
            return true;
        }

        int delta = player.isSneaking() ? -1 : 1;
        AnchorLink singleTarget = null;

        if (anchor.usesFourSideSlots()) {
            int meta = ZiplineMath.getAnchorMeta(world, x, y, z);
            int clickedSlot = ZiplineMath.sideToSlot(meta, side);
            if (clickedSlot >= 0) {
                singleTarget = anchor.getLinkAtSlot(clickedSlot);
            }
        }

        if (singleTarget == null && anchor.getLinkCount() == 1) {
            singleTarget = anchor.getLinks().get(0);
        } else if (singleTarget == null) {
            Vec3 look = player.getLookAngle();
            AnchorLink looked = anchor.findBestLinkForLook(look.x, look.y, look.z);
            if (looked != null && anchor.computeLookDot(looked, look.x, look.y, look.z) > 0.45) {
                singleTarget = looked;
            }
        }

        if (singleTarget != null) {
            int nextTension = ZiplineMath.clampTension(singleTarget.tension + delta);
            if (nextTension == singleTarget.tension) {
                ZiplineChat.sendTranslated(
                    player,
                    delta > 0 ? "message.bta_zipline.tension_max" : "message.bta_zipline.tension_min"
                );
                return true;
            }
            applyTension(world, anchor, x, y, z, singleTarget, nextTension);
            playWrenchEffects(world, x, y, z, nextTension);
            applyWrenchWear(stack, player, world, x, y, z);
            String tName = I18n.getInstance().translateKey("message.bta_zipline.tension." + nextTension);
            String speedStr = formatSpeedPct(nextTension);
            if (ZiplineConfig.cableSagFactor <= 0.0001) {
                ZiplineChat.sendFormatted(player, "message.bta_zipline.tension_set_nosag", tName, speedStr);
            } else {
                ZiplineChat.sendFormatted(player, "message.bta_zipline.tension_set", tName, speedStr);
            }
            return true;
        }

        // Adjust all links attached to this anchor together
        List<AnchorLink> all = new ArrayList<>(anchor.getLinks());
        int changedCount = 0;
        int lastNewTension = ZiplineMath.TENSION_NORMAL;
        for (AnchorLink link : all) {
            int next = ZiplineMath.clampTension(link.tension + delta);
            if (next != link.tension) {
                applyTension(world, anchor, x, y, z, link, next);
                changedCount++;
                lastNewTension = next;
            }
        }

        if (changedCount == 0) {
            ZiplineChat.sendTranslated(
                player,
                delta > 0 ? "message.bta_zipline.tension_max" : "message.bta_zipline.tension_min"
            );
            return true;
        }

        playWrenchEffects(world, x, y, z, lastNewTension);
        applyWrenchWear(stack, player, world, x, y, z);
        String tName = I18n.getInstance().translateKey("message.bta_zipline.tension." + lastNewTension);
        String speedStr = formatSpeedPct(lastNewTension);
        if (ZiplineConfig.cableSagFactor <= 0.0001) {
            ZiplineChat.sendFormatted(player, "message.bta_zipline.tension_all_set_nosag", changedCount, tName, speedStr);
        } else {
            ZiplineChat.sendFormatted(player, "message.bta_zipline.tension_all_set", changedCount, tName, speedStr);
        }
        return true;
    }

    private static String formatSpeedPct(int tension) {
        long pct = Math.round((ZiplineMath.getSpeedMultiplier(tension) - 1.0) * 100.0);
        if (pct > 0) {
            return "+" + pct + "%";
        }
        if (pct < 0) {
            return pct + "%";
        }
        return "0%";
    }

    private static void applyTension(World world, TileEntityZiplineAnchor anchor,
                                     int ax, int ay, int az, AnchorLink link, int newTension) {
        anchor.setLinkTension(link.x, link.y, link.z, newTension);
        world.markBlockNeedsUpdate(ax, ay, az);
        if (world.isBlockLoaded(link.x, link.y, link.z)) {
            TileEntity partnerTe = world.getTileEntity(link.x, link.y, link.z);
            if (partnerTe instanceof TileEntityZiplineAnchor) {
                ((TileEntityZiplineAnchor) partnerTe).setLinkTension(ax, ay, az, newTension);
                world.markBlockNeedsUpdate(link.x, link.y, link.z);
            }
        }
        EntityZiplineCargo.syncCableTension(world, ax, ay, az, link.x, link.y, link.z, newTension);
        EntityZiplineTrolley.syncCableTension(world, ax, ay, az, link.x, link.y, link.z, newTension);
    }

    private static void playWrenchEffects(World world, int x, int y, int z, int tension) {
        float vol = ZiplineConfig.getEffectiveVolume(0.75f);
        if (vol > 0.001f) {
            float pitch = 0.85f + tension * 0.16f;
            world.playSoundEffect(
                null, SoundCategory.WORLD_SOUNDS,
                x + 0.5, y + 0.5, z + 0.5,
                "bta_zipline:zipline.wrench", vol, pitch
            );
        }
        if (ZiplineConfig.particlesEnabled) {
            world.spawnParticle("smoke", x + 0.5, y + 0.72, z + 0.5, 0.0, 0.04, 0.0, 0);
        }
    }

    private static void applyWrenchWear(ItemStack stack, Player player, World world, int x, int y, int z) {
        if (!ZiplineConfig.wrenchDurability || stack == null || player == null || !player.gamemode.consumeBlocks()) {
            return;
        }
        int newDmg = stack.getMetadata() + 1;
        stack.setMetadata(newDmg);
        if (newDmg >= stack.getMaxDamage()) {
            ItemStack offhand = ZiplineOffhandHelper.getOffhandItem(player);
            if (offhand == stack) {
                ZiplineOffhandHelper.clearHandSlot(player, true, -1);
            } else {
                int slot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;
                ZiplineOffhandHelper.clearHandSlot(player, false, slot);
            }
            float vol = ZiplineConfig.getEffectiveVolume(0.7f);
            if (vol > 0.001f) {
                world.playSoundEffect(
                    null, SoundCategory.ENTITY_SOUNDS,
                    x + 0.5, y + 0.5, z + 0.5,
                    "bta_zipline:zipline.detach", vol, 0.6f
                );
            }
            ZiplineChat.sendTranslated(player, "message.bta_zipline.wrench_broke");
        }
    }
}
