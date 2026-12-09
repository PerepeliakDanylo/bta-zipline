package com.bta.zipline.network;

import com.bta.zipline.entity.EntityZiplineCargo;
import com.mojang.nbt.tags.CompoundTag;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.net.entity.EntityTracker;
import net.minecraft.core.net.entity.EntityTrackerEntry;
import net.minecraft.core.net.entity.ITrackedEntry;
import net.minecraft.core.net.entity.IVehicleEntry;
import net.minecraft.core.net.packet.PacketAddEntity;
import net.minecraft.core.world.World;

public class NetEntryZiplineCargo implements IVehicleEntry<EntityZiplineCargo>, ITrackedEntry<EntityZiplineCargo> {
    @Override
    public Class<EntityZiplineCargo> getAppliedClass() {
        return EntityZiplineCargo.class;
    }

    @Override
    public int getTrackingDistance() {
        return 160;
    }

    @Override
    public int getPacketDelay() {
        return 2;
    }

    @Override
    public boolean sendMotionUpdates() {
        return false;
    }

    @Override
    public void onEntityTracked(EntityTracker tracker, EntityTrackerEntry entry, EntityZiplineCargo trackedObject) {
    }

    @Override
    public Entity getEntity(World world, double x, double y, double z, int metadata,
                            boolean hasVelocity, double xd, double yd, double zd,
                            Entity owner, CompoundTag tag) {
        EntityZiplineCargo entity = new EntityZiplineCargo(world);
        entity.setPos(x, y, z);
        return entity;
    }

    @Override
    public PacketAddEntity getSpawnPacket(EntityTrackerEntry tracker, EntityZiplineCargo trackedObject) {
        return new PacketAddEntity(trackedObject);
    }
}
