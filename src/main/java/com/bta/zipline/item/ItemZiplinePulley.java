package com.bta.zipline.item;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.ZiplineRideHelper;
import com.bta.zipline.block.BlockLogicZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;

public class ItemZiplinePulley extends Item {
    private final boolean reinforced;
    private final boolean doubleCarrier;

    public ItemZiplinePulley(String name, String namespaceId, int id) {
        this(name, namespaceId, id, false, false);
    }

    public ItemZiplinePulley(String name, String namespaceId, int id, boolean reinforced) {
        this(name, namespaceId, id, reinforced, false);
    }

    public ItemZiplinePulley(String name, String namespaceId, int id, boolean reinforced, boolean doubleCarrier) {
        super(name, namespaceId, id);
        this.reinforced = reinforced;
        this.doubleCarrier = doubleCarrier;
        setMaxStackSize(1);
        setMaxDamage(reinforced ? 0 : 256);
    }

    public boolean isReinforced() {
        return this.reinforced;
    }

    public boolean isDoubleCarrier() {
        return this.doubleCarrier;
    }

    @Override
    public boolean onUseItemOnBlock(ItemStack stack, Player player, World world,
                                    int x, int y, int z, Side side,
                                    double hitX, double hitY) {
        if (player == null || world.getBlockId(x, y, z) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
            return false;
        }
        if (!player.isSneaking()) {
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

        AnchorLink target = BlockLogicZiplineAnchor.selectTargetLink(world, anchor, x, y, z, side, player.getLookAngle());
        if (target == null) {
            return false;
        }
        int slotA = anchor.getEffectiveSlot(target);
        int slotB = anchor.getPartnerSlot(target.x, target.y, target.z, x, y, z);
        int damage = (!this.reinforced && stack != null) ? stack.getMetadata() : 0;
        boolean placed = EntityZiplineCargo.parkNewPulley(
            world, player,
            x, y, z,
            target.x, target.y, target.z,
            slotA, slotB, target.tension,
            this.reinforced, this.doubleCarrier, damage
        );
        if (placed && player.gamemode.consumeBlocks() && stack != null) {
            ItemStack offhand = ZiplineOffhandHelper.getOffhandItem(player);
            if (offhand == stack) {
                ZiplineOffhandHelper.clearHandSlot(player, true, -1);
            } else {
                stack.consumeItem(player);
            }
        }
        return true;
    }

    @Override
    public ItemStack onUseItem(ItemStack stack, World world, Player player) {
        if (world.isClientSide || player == null || player.isSneaking() || player.vehicle instanceof EntityZiplineTrolley) {
            return stack;
        }

        Vec3 look = player.getLookAngle();
        double eyeX = player.x;
        double eyeY = player.y + player.getHeadHeight();
        double eyeZ = player.z;
        double endRayX = eyeX + look.x * 4.5;
        double endRayY = eyeY + look.y * 4.5;
        double endRayZ = eyeZ + look.z * 4.5;
        double rayMinX = Math.min(eyeX, endRayX) - 2.0;
        double rayMaxX = Math.max(eyeX, endRayX) + 2.0;
        double rayMinY = Math.min(eyeY, endRayY) - 2.0;
        double rayMaxY = Math.max(eyeY, endRayY) + 2.0;
        double rayMinZ = Math.min(eyeZ, endRayZ) - 2.0;
        double rayMaxZ = Math.max(eyeZ, endRayZ) + 2.0;
        double maxAnchorDistSq = (ZiplineConfig.maxCableLength + 8.0) * (ZiplineConfig.maxCableLength + 8.0);

        int bestAX = 0, bestAY = 0, bestAZ = 0;
        int bestBX = 0, bestBY = 0, bestBZ = 0;
        int bestSlotA = -1, bestSlotB = -1;
        int bestTension = ZiplineMath.TENSION_NORMAL;
        double bestT = 0.5;
        double bestDistSq = 1.65 * 1.65;
        boolean found = false;

        for (TileEntity te : world.loadedTileEntityList) {
            if (!(te instanceof TileEntityZiplineAnchor)) {
                continue;
            }
            TileEntityZiplineAnchor anchor = (TileEntityZiplineAnchor) te;
            if (!anchor.hasAnyLinks()) {
                continue;
            }
            if (anchor.getDistanceFrom(eyeX, eyeY, eyeZ) > maxAnchorDistSq) {
                continue;
            }

            for (AnchorLink link : anchor.getLinks()) {
                int ox = link.x, oy = link.y, oz = link.z;
                if (world.isBlockLoaded(ox, oy, oz) && ZiplineMath.compareBlockPos(anchor.x, anchor.y, anchor.z, ox, oy, oz) > 0) {
                    continue;
                }
                int slotA = anchor.getEffectiveSlot(link);
                int slotB = anchor.getPartnerSlot(ox, oy, oz, anchor.x, anchor.y, anchor.z);
                double[] a = ZiplineMath.attachPoint(world, anchor.x, anchor.y, anchor.z, slotA);
                double[] b = ZiplineMath.attachPoint(world, ox, oy, oz, slotB);

                if (Math.max(a[0], b[0]) < rayMinX || Math.min(a[0], b[0]) > rayMaxX) continue;
                if (Math.max(a[2], b[2]) < rayMinZ || Math.min(a[2], b[2]) > rayMaxZ) continue;
                if (Math.max(a[1], b[1]) < rayMinY || Math.min(a[1], b[1]) - 3.0 > rayMaxY) continue;

                for (int s = 0; s <= 7; s++) {
                    double rayDist = 1.0 + s * 0.5;
                    double qx = eyeX + look.x * rayDist;
                    double qy = eyeY + look.y * rayDist;
                    double qz = eyeZ + look.z * rayDist;

                    double[] hit = ZiplineMath.findClosestT(a[0], a[1], a[2], b[0], b[1], b[2], link.tension, qx, qy, qz);
                    if (hit[1] < bestDistSq) {
                        bestDistSq = hit[1];
                        bestT = hit[0];
                        bestAX = anchor.x;
                        bestAY = anchor.y;
                        bestAZ = anchor.z;
                        bestBX = ox;
                        bestBY = oy;
                        bestBZ = oz;
                        bestSlotA = slotA;
                        bestSlotB = slotB;
                        bestTension = link.tension;
                        found = true;
                    }
                }
            }
        }

        if (found) {
            boolean fromOffhand = (stack != null && stack == ZiplineOffhandHelper.getOffhandItem(player));
            int mainSlot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;
            double[] a = ZiplineMath.attachPoint(world, bestAX, bestAY, bestAZ, bestSlotA);
            double[] b = ZiplineMath.attachPoint(world, bestBX, bestBY, bestBZ, bestSlotB);
            double[] tangent = ZiplineMath.getTangent(a[0], a[1], a[2], b[0], b[1], b[2], bestTension, bestT);
            double dot = tangent[0] * look.x + tangent[1] * look.y + tangent[2] * look.z;
            if (dot < 0.0) {
                ZiplineRideHelper.startRide(world, player, bestBX, bestBY, bestBZ, bestAX, bestAY, bestAZ, bestSlotB, bestSlotA, bestTension, 1.0 - bestT, true, this.reinforced, this.doubleCarrier, false, 0, stack, fromOffhand, mainSlot);
            } else {
                ZiplineRideHelper.startRide(world, player, bestAX, bestAY, bestAZ, bestBX, bestBY, bestBZ, bestSlotA, bestSlotB, bestTension, bestT, true, this.reinforced, this.doubleCarrier, false, 0, stack, fromOffhand, mainSlot);
            }
        }
        return stack;
    }
}
