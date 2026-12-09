package com.bta.zipline.network;

import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.entity.EntityZiplineCargo;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

public class PacketZiplinePull implements NetworkMessage {
    public static final byte ACTION_STOP = 0;
    public static final byte ACTION_STEP = 1;
    public static final byte ACTION_HOLD_ATTRACT = 2;
    public static final byte ACTION_HOLD_REPEL = 3;

    public static final byte TOOL_NONE = 0;
    public static final byte TOOL_MAGNET = 2;

    private int entityId;
    private byte action;
    private byte toolKind;

    public PacketZiplinePull() {
    }

    public PacketZiplinePull(int entityId, byte action, byte toolKind) {
        this.entityId = entityId;
        this.action = action;
        this.toolKind = toolKind;
    }

    @Override
    public void encodeToUniversalPacket(UniversalPacket packet) {
        packet.writeInt(this.entityId);
        packet.writeByte(this.action);
        packet.writeByte(this.toolKind);
    }

    @Override
    public void decodeFromUniversalPacket(UniversalPacket packet) {
        this.entityId = packet.readInt();
        this.action = packet.readByte();
        this.toolKind = packet.readByte();
    }

    @Override
    public void handle(NetworkContext context) {
        if (context == null || context.player == null) {
            return;
        }
        handleServerAction(context.player, this.entityId, this.action, this.toolKind);
    }

    public static ItemStack findHeldMagnetStack(Player player) {
        if (player == null) {
            return null;
        }
        ZiplineOffhandHelper.HandPick active = ZiplineOffhandHelper.getActiveHandItem(player);
        if (toolKindOf(active.stack) == TOOL_MAGNET) {
            return active.stack;
        }
        ItemStack main = player.getHeldItem();
        if (toolKindOf(main) == TOOL_MAGNET) {
            return main;
        }
        ItemStack offhand = ZiplineOffhandHelper.getOffhandItem(player);
        if (toolKindOf(offhand) == TOOL_MAGNET) {
            return offhand;
        }
        return null;
    }

    public static byte detectHeldToolKind(Player player) {
        return findHeldMagnetStack(player) != null ? TOOL_MAGNET : TOOL_NONE;
    }

    public static byte toolKindOf(ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return TOOL_NONE;
        }
        if (stack.getItem() == ZiplineMod.ZIPLINE_MAGNET) {
            return TOOL_MAGNET;
        }
        return TOOL_NONE;
    }

    public static void handleServerAction(Player player, int entityId, byte action, byte toolKind) {
        if (player == null || player.world == null || player.world.isClientSide) {
            return;
        }
        EntityZiplineCargo target = null;
        for (Object obj : player.world.loadedEntityList) {
            if (obj instanceof Entity && ((Entity) obj).id == entityId && obj instanceof EntityZiplineCargo) {
                target = (EntityZiplineCargo) obj;
                break;
            }
        }
        if (target == null || target.removed) {
            return;
        }
        if (action == ACTION_STOP) {
            target.stopPullBy(player);
            return;
        }
        ItemStack magnetStack = findHeldMagnetStack(player);
        if (toolKind != TOOL_MAGNET || magnetStack == null) {
            target.stopPullBy(player);
            return;
        }
        if (player.distanceTo(target) > 29.5) {
            target.stopPullBy(player);
            return;
        }
        boolean repel = magnetStack.getMetadata() == 1;
        if (action == ACTION_STEP) {
            target.applyMagnetStep(player, repel);
        } else if (action == ACTION_HOLD_ATTRACT || action == ACTION_HOLD_REPEL) {
            target.applyMagnetHold(player, repel);
        }
    }
}
