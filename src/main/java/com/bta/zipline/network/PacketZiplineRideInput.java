package com.bta.zipline.network;

import com.bta.zipline.entity.EntityZiplineTrolley;
import net.minecraft.core.entity.player.Player;
import turniplabs.halplibe.helper.network.NetworkMessage;
import turniplabs.halplibe.helper.network.UniversalPacket;

public class PacketZiplineRideInput implements NetworkMessage {
    private float forwardInput;
    private boolean jumpPressed;

    public PacketZiplineRideInput() {
    }

    public PacketZiplineRideInput(float forwardInput, boolean jumpPressed) {
        this.forwardInput = forwardInput;
        this.jumpPressed = jumpPressed;
    }

    @Override
    public void encodeToUniversalPacket(UniversalPacket packet) {
        packet.writeDouble(this.forwardInput);
        packet.writeBoolean(this.jumpPressed);
    }

    @Override
    public void decodeFromUniversalPacket(UniversalPacket packet) {
        this.forwardInput = (float) packet.readDouble();
        this.jumpPressed = packet.readBoolean();
    }

    @Override
    public void handle(NetworkContext context) {
        if (context == null || context.player == null) {
            return;
        }
        handleServerInput(context.player, this.forwardInput, this.jumpPressed);
    }

    public static void handleServerInput(Player player, float forwardInput, boolean jumpPressed) {
        if (player == null || player.world == null || player.world.isClientSide) {
            return;
        }
        if (player.vehicle instanceof EntityZiplineTrolley) {
            ((EntityZiplineTrolley) player.vehicle).setRideInput(forwardInput, jumpPressed);
        }
    }
}
