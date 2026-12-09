package com.bta.zipline.block;

import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.net.packet.Packet;
import net.minecraft.core.net.packet.PacketTileEntityData;
import net.minecraft.core.world.World;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class TileEntityZiplineAnchor extends TileEntity {
    public static final class AnchorLink {
        public final int x;
        public final int y;
        public final int z;
        public int slot;
        public int tension;

        public AnchorLink(int x, int y, int z, int slot, int tension) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.slot = slot;
            this.tension = ZiplineMath.clampTension(tension);
        }
    }

    private final List<AnchorLink> links = new ArrayList<>();
    private int pruneCooldown = 40;

    @Override
    public void tick() {
        if (this.worldObj == null || this.worldObj.isClientSide || links.isEmpty()) {
            return;
        }
        if (--this.pruneCooldown > 0) {
            return;
        }
        this.pruneCooldown = 40;
        boolean removedAny = false;
        for (int i = links.size() - 1; i >= 0; i--) {
            AnchorLink link = links.get(i);
            if (!this.worldObj.isBlockLoaded(link.x, link.y, link.z)) {
                continue;
            }
            if (this.worldObj.getBlockId(link.x, link.y, link.z) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
                links.remove(i);
                removedAny = true;
                continue;
            }
            TileEntity partnerTe = this.worldObj.getTileEntity(link.x, link.y, link.z);
            if (partnerTe instanceof TileEntityZiplineAnchor && !((TileEntityZiplineAnchor) partnerTe).hasLink(this.x, this.y, this.z)) {
                links.remove(i);
                removedAny = true;
            }
        }
        if (removedAny) {
            setChanged();
            this.worldObj.markBlockNeedsUpdate(this.x, this.y, this.z);
        }
    }

    public List<AnchorLink> getLinks() {
        return Collections.unmodifiableList(links);
    }

    public int getLinkCount() {
        return links.size();
    }

    public boolean hasAnyLinks() {
        return !links.isEmpty();
    }

    public int getEffectiveMaxLinks() {
        return ZiplineConfig.fourSideAnchors ? 4 : ZiplineConfig.maxLinksPerAnchor;
    }

    public boolean usesFourSideSlots() {
        return ZiplineConfig.fourSideAnchors && links.size() <= 4;
    }

    public boolean hasLink(int ox, int oy, int oz) {
        return getLink(ox, oy, oz) != null;
    }

    public AnchorLink getLink(int ox, int oy, int oz) {
        for (AnchorLink link : links) {
            if (link.x == ox && link.y == oy && link.z == oz) {
                return link;
            }
        }
        return null;
    }

    public AnchorLink getLinkAtSlot(int slot) {
        if (!usesFourSideSlots() || slot < 0 || slot > 3) {
            return null;
        }
        for (AnchorLink link : links) {
            if (getEffectiveSlot(link) == slot) {
                return link;
            }
        }
        return null;
    }

    public int getEffectiveSlot(AnchorLink link) {
        if (!usesFourSideSlots() || link == null) {
            return -1;
        }
        int usedMask = 0;
        int[] assigned = new int[links.size()];
        for (int i = 0; i < links.size(); i++) {
            assigned[i] = -1;
            AnchorLink l = links.get(i);
            if (l.slot >= 0 && l.slot <= 3 && (usedMask & (1 << l.slot)) == 0) {
                assigned[i] = l.slot;
                usedMask |= (1 << l.slot);
            }
        }
        int meta = ZiplineMath.getAnchorMeta(this.worldObj, this.x, this.y, this.z);
        for (int i = 0; i < links.size(); i++) {
            AnchorLink l = links.get(i);
            if (assigned[i] == -1) {
                int pref = ZiplineMath.bestSlotForDirection(meta, l.x - this.x, l.y - this.y, l.z - this.z);
                for (int offset = 0; offset < 4; offset++) {
                    int candidate = (pref + offset) & 3;
                    if ((usedMask & (1 << candidate)) == 0) {
                        assigned[i] = candidate;
                        usedMask |= (1 << candidate);
                        break;
                    }
                }
            }
            if (l == link) {
                return assigned[i];
            }
        }
        return -1;
    }

    private boolean isSlotOccupied(int slot) {
        for (AnchorLink link : links) {
            if (link.slot == slot) {
                return true;
            }
        }
        return false;
    }

    public boolean addLink(int ox, int oy, int oz) {
        return addLink(ox, oy, oz, -1, ZiplineMath.TENSION_NORMAL);
    }

    public boolean addLink(int ox, int oy, int oz, int preferredSlot) {
        return addLink(ox, oy, oz, preferredSlot, ZiplineMath.TENSION_NORMAL);
    }

    public boolean addLink(int ox, int oy, int oz, int preferredSlot, int tension) {
        if (ox == x && oy == y && oz == z) {
            return false;
        }
        if (hasLink(ox, oy, oz) || links.size() >= getEffectiveMaxLinks()) {
            return false;
        }
        int assignedSlot = -1;
        if (ZiplineConfig.fourSideAnchors) {
            if (preferredSlot >= 0 && preferredSlot <= 3 && !isSlotOccupied(preferredSlot)) {
                assignedSlot = preferredSlot;
            } else {
                int meta = ZiplineMath.getAnchorMeta(this.worldObj, this.x, this.y, this.z);
                int dirSlot = ZiplineMath.bestSlotForDirection(meta, ox - this.x, oy - this.y, oz - this.z);
                for (int offset = 0; offset < 4; offset++) {
                    int candidate = (dirSlot + offset) & 3;
                    if (!isSlotOccupied(candidate)) {
                        assignedSlot = candidate;
                        break;
                    }
                }
            }
        }
        links.add(new AnchorLink(ox, oy, oz, assignedSlot, tension));
        setChanged();
        return true;
    }

    public boolean removeLink(int ox, int oy, int oz) {
        for (int i = 0; i < links.size(); i++) {
            AnchorLink link = links.get(i);
            if (link.x == ox && link.y == oy && link.z == oz) {
                links.remove(i);
                setChanged();
                return true;
            }
        }
        return false;
    }

    public AnchorLink popLastLink() {
        if (links.isEmpty()) {
            return null;
        }
        AnchorLink removed = links.remove(links.size() - 1);
        setChanged();
        return removed;
    }

    public boolean setLinkTension(int ox, int oy, int oz, int newTension) {
        AnchorLink link = getLink(ox, oy, oz);
        if (link == null) {
            return false;
        }
        int clamped = ZiplineMath.clampTension(newTension);
        if (link.tension == clamped) {
            return false;
        }
        link.tension = clamped;
        setChanged();
        return true;
    }

    public AnchorLink findBestLinkForLook(double lookX, double lookY, double lookZ) {
        if (links.isEmpty()) {
            return null;
        }
        AnchorLink best = links.get(0);
        double bestDot = -Double.MAX_VALUE;
        for (AnchorLink link : links) {
            double dot = computeLookDot(link, lookX, lookY, lookZ);
            if (dot > bestDot) {
                bestDot = dot;
                best = link;
            }
        }
        return best;
    }

    public double computeLookDot(AnchorLink link, double lookX, double lookY, double lookZ) {
        int slotA = getEffectiveSlot(link);
        int slotB = getPartnerSlot(link.x, link.y, link.z, this.x, this.y, this.z);
        double[] a = ZiplineMath.attachPoint(this.worldObj, this.x, this.y, this.z, slotA);
        double[] b = ZiplineMath.attachPoint(this.worldObj, link.x, link.y, link.z, slotB);
        double[] tangent = ZiplineMath.getTangent(
            a[0], a[1], a[2],
            b[0], b[1], b[2],
            link.tension,
            0.05
        );
        return tangent[0] * lookX + tangent[1] * lookY + tangent[2] * lookZ;
    }

    public int getPartnerSlot(int px, int py, int pz, int ax, int ay, int az) {
        if (this.worldObj == null || !this.worldObj.isBlockLoaded(px, py, pz)) {
            return -1;
        }
        TileEntity te = this.worldObj.getTileEntity(px, py, pz);
        if (te instanceof TileEntityZiplineAnchor) {
            TileEntityZiplineAnchor partner = (TileEntityZiplineAnchor) te;
            AnchorLink reverse = partner.getLink(ax, ay, az);
            if (reverse != null) {
                return partner.getEffectiveSlot(reverse);
            }
        }
        return -1;
    }

    @Override
    public void readFromNBT(CompoundTag tag) {
        super.readFromNBT(tag);
        links.clear();
        if (tag.containsKey("Links")) {
            ListTag list = tag.getList("Links");
            for (int i = 0; i < list.tagCount(); i++) {
                CompoundTag entry = (CompoundTag) list.tagAt(i);
                int lx = entry.getInteger("X");
                int ly = entry.getInteger("Y");
                int lz = entry.getInteger("Z");
                int slot = entry.containsKey("Slot") ? entry.getInteger("Slot") : -1;
                int tension = entry.containsKey("Tension") ? entry.getInteger("Tension") : ZiplineMath.TENSION_NORMAL;
                links.add(new AnchorLink(lx, ly, lz, slot, tension));
            }
        }
    }

    @Override
    public void writeToNBT(CompoundTag tag) {
        super.writeToNBT(tag);
        ListTag list = new ListTag();
        for (AnchorLink link : links) {
            CompoundTag entry = new CompoundTag();
            entry.putInt("X", link.x);
            entry.putInt("Y", link.y);
            entry.putInt("Z", link.z);
            entry.putInt("Slot", link.slot);
            entry.putInt("Tension", link.tension);
            list.addTag(entry);
        }
        tag.put("Links", list);
    }

    @Override
    public Packet getDescriptionPacket() {
        return new PacketTileEntityData(this);
    }

    @Override
    public boolean canBeCarried(World world, Entity entity) {
        return false;
    }
}
