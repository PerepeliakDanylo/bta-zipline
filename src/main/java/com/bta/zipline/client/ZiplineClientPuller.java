package com.bta.zipline.client;

import com.bta.zipline.ZiplineClientInput;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.entity.EntityZiplineTrolley;
import com.bta.zipline.network.PacketZiplinePull;
import com.bta.zipline.network.PacketZiplineRideInput;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import turniplabs.halplibe.helper.network.NetworkHandler;

@Environment(EnvType.CLIENT)
public final class ZiplineClientPuller {
    private static final int HOLD_THRESHOLD_TICKS = 6;

    private static int lockedEntityId = -1;
    private static int holdTicks = 0;
    private static boolean holdModeSent = false;
    private static boolean wasKeyDown = false;

    private static float lastSentForward = Float.NaN;
    private static boolean lastSentJump = false;
    private static int rideSyncCounter = 0;

    private ZiplineClientPuller() {
    }

    public static void tick(Minecraft mc) {
        if (mc == null) {
            ClientPulleyTracker.reset();
            abortHold(null);
            resetRideInput();
            return;
        }
        ClientPulleyTracker.tick(mc.thePlayer);
        tickRideInput(mc);

        if (mc.currentWorld == null || mc.thePlayer == null || mc.currentScreen != null) {
            abortHold(mc);
            return;
        }

        Player player = mc.thePlayer;
        ItemStack magnet = PacketZiplinePull.findHeldMagnetStack(player);
        if (magnet == null) {
            abortHold(mc);
            return;
        }

        double maxRange = 29.5;
        boolean keyDown = ZiplineKeybinds.getOrCreatePullKey().isPressed();
        boolean repel = magnet.getMetadata() == 1;

        if (!keyDown) {
            if (wasKeyDown && lockedEntityId != -1) {
                EntityZiplineCargo locked = findById(mc, lockedEntityId);
                if (locked != null && !locked.removed && player.distanceTo(locked) <= maxRange) {
                    if (!holdModeSent && holdTicks > 0 && holdTicks < HOLD_THRESHOLD_TICKS) {
                        sendAction(mc, lockedEntityId, PacketZiplinePull.ACTION_STEP, PacketZiplinePull.TOOL_MAGNET);
                    } else if (holdModeSent) {
                        sendAction(mc, lockedEntityId, PacketZiplinePull.ACTION_STOP, PacketZiplinePull.TOOL_MAGNET);
                    }
                } else if (holdModeSent) {
                    sendAction(mc, lockedEntityId, PacketZiplinePull.ACTION_STOP, PacketZiplinePull.TOOL_MAGNET);
                }
            }
            clearState();
            return;
        }

        if (!wasKeyDown) {
            EntityZiplineCargo aimed = EntityZiplineCargo.findAimedCargo(mc.currentWorld, player, maxRange);
            if (aimed != null) {
                lockedEntityId = aimed.id;
                holdTicks = 1;
                holdModeSent = false;
            } else {
                lockedEntityId = -1;
                holdTicks = 0;
                holdModeSent = false;
            }
            wasKeyDown = true;
            return;
        }

        wasKeyDown = true;
        if (lockedEntityId == -1) {
            return;
        }

        EntityZiplineCargo locked = findById(mc, lockedEntityId);
        if (locked == null || locked.removed || player.distanceTo(locked) > maxRange) {
            abortHold(mc);
            wasKeyDown = true;
            return;
        }

        holdTicks++;
        if (holdTicks >= HOLD_THRESHOLD_TICKS) {
            holdModeSent = true;
            byte action = repel ? PacketZiplinePull.ACTION_HOLD_REPEL : PacketZiplinePull.ACTION_HOLD_ATTRACT;
            sendAction(mc, lockedEntityId, action, PacketZiplinePull.TOOL_MAGNET);
        }
    }

    private static void abortHold(Minecraft mc) {
        if (holdModeSent && lockedEntityId != -1 && mc != null && mc.thePlayer != null && mc.currentWorld != null) {
            sendAction(mc, lockedEntityId, PacketZiplinePull.ACTION_STOP, PacketZiplinePull.TOOL_MAGNET);
        }
        clearState();
    }

    private static void clearState() {
        lockedEntityId = -1;
        holdTicks = 0;
        holdModeSent = false;
        wasKeyDown = false;
    }

    private static EntityZiplineCargo findById(Minecraft mc, int id) {
        for (Object obj : mc.currentWorld.loadedEntityList) {
            if (obj instanceof Entity && ((Entity) obj).id == id && obj instanceof EntityZiplineCargo) {
                return (EntityZiplineCargo) obj;
            }
        }
        return null;
    }

    private static void sendAction(Minecraft mc, int entityId, byte action, byte toolKind) {
        if (!mc.isMultiplayerWorld()) {
            PacketZiplinePull.handleServerAction(mc.thePlayer, entityId, action, toolKind);
        } else {
            NetworkHandler.sendToServer(new PacketZiplinePull(entityId, action, toolKind));
        }
    }

    private static void resetRideInput() {
        lastSentForward = Float.NaN;
        lastSentJump = false;
        rideSyncCounter = 0;
    }

    private static void tickRideInput(Minecraft mc) {
        if (mc.currentWorld == null || mc.thePlayer == null || !(mc.thePlayer.vehicle instanceof EntityZiplineTrolley)) {
            resetRideInput();
            return;
        }
        Player player = mc.thePlayer;
        float forward = (mc.currentScreen == null) ? ZiplineClientInput.getForward(player) : 0.0f;
        boolean jump = (mc.currentScreen == null) && ZiplineClientInput.isJumping(player);
        if (!mc.isMultiplayerWorld()) {
            PacketZiplineRideInput.handleServerInput(player, forward, jump);
            return;
        }
        rideSyncCounter++;
        boolean changed = Float.isNaN(lastSentForward)
            || Math.abs(forward - lastSentForward) > 0.01f
            || jump != lastSentJump
            || rideSyncCounter >= 4;
        if (changed) {
            lastSentForward = forward;
            lastSentJump = jump;
            rideSyncCounter = 0;
            NetworkHandler.sendToServer(new PacketZiplineRideInput(forward, jump));
        }
    }
}
