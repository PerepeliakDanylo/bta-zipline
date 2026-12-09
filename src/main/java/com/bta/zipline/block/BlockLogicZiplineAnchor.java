package com.bta.zipline.block;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.ZiplineOffhandHelper.HandPick;
import com.bta.zipline.ZiplineRideHelper;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.item.ItemZiplinePulley;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.entity.Mob;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;
import net.minecraft.core.world.WorldSource;

import java.util.ArrayList;
import java.util.List;

public class BlockLogicZiplineAnchor extends BlockLogic {
    public BlockLogicZiplineAnchor(Block<?> block) {
        super(block, Material.wood);
        setBlockBounds(0.25, 0.0, 0.25, 0.75, 0.875, 0.75);
    }

    @Override
    public AABB getBlockBoundsFromState(WorldSource world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        return ZiplineMath.getAnchorBounds(meta);
    }

    @Override
    public void onBlockPlacedByMob(World world, int x, int y, int z, Side side, Mob mob,
                                   double xPlaced, double yPlaced) {
        int meta = (mob != null && mob.isSneaking()) ? ZiplineMath.META_FLOOR : sideToMeta(side);
        world.setBlockMetadataWithNotify(x, y, z, meta);
    }

    @Override
    public void onBlockPlacedOnSide(World world, int x, int y, int z, Side side,
                                    double xPlaced, double yPlaced) {
        world.setBlockMetadataWithNotify(x, y, z, sideToMeta(side));
    }

    private static int sideToMeta(Side side) {
        if (side == null) {
            return ZiplineMath.META_FLOOR;
        }
        switch (side) {
            case BOTTOM:
                return ZiplineMath.META_CEILING;
            case SOUTH:
                return ZiplineMath.META_WALL_NORTH;
            case NORTH:
                return ZiplineMath.META_WALL_SOUTH;
            case EAST:
                return ZiplineMath.META_WALL_WEST;
            case WEST:
                return ZiplineMath.META_WALL_EAST;
            case TOP:
            default:
                return ZiplineMath.META_FLOOR;
        }
    }

    @Override
    public boolean isCubeShaped() {
        return false;
    }

    @Override
    public boolean isSolidRender() {
        return false;
    }

    @Override
    public boolean blocksLight() {
        return false;
    }

    @Override
    public boolean onBlockRightClicked(World world, int x, int y, int z,
                                       Player player, Side side,
                                       double xPlaced, double yPlaced) {
        if (player == null) {
            return false;
        }

        // Let ItemZiplineCable and ItemZiplineWrench handle linking and tensioning (from main hand or prioritized offhand)
        HandPick active = ZiplineOffhandHelper.getActiveHandItem(player);
        ItemStack activeStack = active.stack;
        if (activeStack != null && (activeStack.getItem() == ZiplineMod.ZIPLINE_CABLE || activeStack.getItem() == ZiplineMod.ZIPLINE_WRENCH)) {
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

        boolean holdingPulley = activeStack != null && activeStack.getItem() instanceof ItemZiplinePulley;
        boolean reinforcedPulley = holdingPulley && ((ItemZiplinePulley) activeStack.getItem()).isReinforced();
        boolean doublePulley = holdingPulley && ((ItemZiplinePulley) activeStack.getItem()).isDoubleCarrier();

        if (player.isSneaking()) {
            if (holdingPulley) {
                if (!anchor.hasAnyLinks()) {
                    ZiplineChat.sendTranslated(player, "message.bta_zipline.no_links");
                    return true;
                }
                Vec3 look = player.getLookAngle();
                AnchorLink target = selectTargetLink(world, anchor, x, y, z, side, look);
                if (target == null) {
                    return false;
                }
                int slotA = anchor.getEffectiveSlot(target);
                int slotB = anchor.getPartnerSlot(target.x, target.y, target.z, x, y, z);
                int dmg = !reinforcedPulley ? activeStack.getMetadata() : 0;
                boolean placed = EntityZiplineCargo.parkNewPulley(
                    world, player,
                    x, y, z,
                    target.x, target.y, target.z,
                    slotA, slotB, target.tension,
                    reinforcedPulley, doublePulley, dmg
                );
                if (placed && player.gamemode.consumeBlocks()) {
                    if (active.fromOffhand) {
                        ZiplineOffhandHelper.clearHandSlot(player, true, -1);
                    } else {
                        activeStack.consumeItem(player);
                    }
                }
                return true;
            }

            AnchorLink removed = anchor.popLastLink();
            if (removed == null) {
                ZiplineChat.sendTranslated(player, "message.bta_zipline.no_links");
                return true;
            }
            unlinkPartner(world, removed.x, removed.y, removed.z, x, y, z);
            world.markBlockNeedsUpdate(x, y, z);
            if (player.gamemode.consumeBlocks()) {
                ItemStack drop = new ItemStack(ZiplineMod.ZIPLINE_CABLE, 1);
                player.inventory.insertItem(drop, false);
                if (drop.stackSize > 0) {
                    world.dropItem(x, y, z, drop);
                }
            }
            float vol = ZiplineConfig.getEffectiveVolume(0.7f);
            if (vol > 0.001f) {
                world.playSoundEffect(
                    null, SoundCategory.WORLD_SOUNDS,
                    x + 0.5, y + 0.5, z + 0.5,
                    "bta_zipline:zipline.detach", vol, 0.9f
                );
            }
            ZiplineChat.sendTranslated(player, "message.bta_zipline.unlinked");
            return true;
        }

        if (!anchor.hasAnyLinks()) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.no_links");
            return true;
        }

        if (!holdingPulley && !ZiplineConfig.allowHandSlide) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.need_pulley");
            return true;
        }

        Vec3 look = player.getLookAngle();
        AnchorLink target = selectTargetLink(world, anchor, x, y, z, side, look);
        if (target == null) {
            return false;
        }
        int slotA = anchor.getEffectiveSlot(target);
        int slotB = anchor.getPartnerSlot(target.x, target.y, target.z, x, y, z);
        int mainSlot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;
        return ZiplineRideHelper.startRide(
            world, player,
            x, y, z,
            target.x, target.y, target.z,
            slotA, slotB, target.tension,
            0.02, holdingPulley, reinforcedPulley, doublePulley, false, 0,
            holdingPulley ? activeStack : null,
            active.fromOffhand,
            mainSlot
        );
    }

    public static AnchorLink selectTargetLink(World world, TileEntityZiplineAnchor anchor,
                                              int x, int y, int z, Side side, Vec3 look) {
        if (anchor.usesFourSideSlots()) {
            int meta = ZiplineMath.getAnchorMeta(world, x, y, z);
            int clickedSlot = ZiplineMath.sideToSlot(meta, side);
            if (clickedSlot >= 0) {
                AnchorLink bySide = anchor.getLinkAtSlot(clickedSlot);
                if (bySide != null) {
                    return bySide;
                }
            }
        }
        return anchor.findBestLinkForLook(look.x, look.y, look.z);
    }

    @Override
    public void onBlockRemoved(World world, int x, int y, int z, int data) {
        if (!world.isClientSide) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityZiplineAnchor) {
                TileEntityZiplineAnchor anchor = (TileEntityZiplineAnchor) te;
                List<AnchorLink> copy = new ArrayList<>(anchor.getLinks());
                for (AnchorLink target : copy) {
                    unlinkPartner(world, target.x, target.y, target.z, x, y, z);
                    world.dropItem(x, y, z, new ItemStack(ZiplineMod.ZIPLINE_CABLE, 1));
                }
            }
        }
        super.onBlockRemoved(world, x, y, z, data);
    }

    private static void unlinkPartner(World world, int px, int py, int pz, int x, int y, int z) {
        if (!world.isBlockLoaded(px, py, pz)) {
            return;
        }
        TileEntity partnerTe = world.getTileEntity(px, py, pz);
        if (partnerTe instanceof TileEntityZiplineAnchor) {
            ((TileEntityZiplineAnchor) partnerTe).removeLink(x, y, z);
            world.markBlockNeedsUpdate(px, py, pz);
        }
    }
}
