package com.bta.zipline;

import com.bta.zipline.entity.EntityZiplineTrolley;
import com.bta.zipline.item.ItemZiplinePulley;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.world.World;

public final class ZiplineRideHelper {
    private ZiplineRideHelper() {
    }

    public static boolean isHoldingPulley(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack held = player.getHeldItem();
        return held != null && held.getItem() instanceof ItemZiplinePulley;
    }

    public static boolean isHoldingReinforcedPulley(Player player) {
        if (player == null) {
            return false;
        }
        ItemStack held = player.getHeldItem();
        return held != null && held.getItem() instanceof ItemZiplinePulley
            && ((ItemZiplinePulley) held.getItem()).isReinforced();
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley) {
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley,
            usingPulley && isHoldingReinforcedPulley(player),
            false, 0
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean fromParkedCargo,
                                    int parkedPulleyDamage) {
        if (world == null || player == null) {
            return false;
        }
        if (player.vehicle instanceof EntityZiplineTrolley) {
            return false;
        }
        if (world.isClientSide) {
            return true;
        }

        double initSpeed = usingPulley
            ? (ZiplineConfig.minSpeed * (reinforced ? 1.12 : 1.0))
            : (ZiplineConfig.minSpeed * 0.65);
        EntityZiplineTrolley trolley = new EntityZiplineTrolley(
            world,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress,
            initSpeed,
            usingPulley,
            reinforced,
            fromParkedCargo,
            parkedPulleyDamage
        );
        world.entityJoinedWorld(trolley);
        player.startRiding(trolley);
        trolley.positionRider();
        // Snap initial previous pos once on mount so the first tick interpolates cleanly from the cable start
        player.xo = player.x;
        player.yo = player.y;
        player.zo = player.z;

        float vol = ZiplineConfig.getEffectiveVolume(0.7f);
        if (vol > 0.001f) {
            world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                trolley.x, trolley.y, trolley.z,
                "bta_zipline:zipline.attach", vol, usingPulley ? (reinforced ? 1.12f : 1.0f) : 0.85f
            );
        }
        return true;
    }
}
