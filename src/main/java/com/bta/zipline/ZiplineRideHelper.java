package com.bta.zipline;

import com.bta.zipline.ZiplineOffhandHelper.HandPick;
import com.bta.zipline.entity.EntityZiplineCargo;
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
        HandPick pick = ZiplineOffhandHelper.getActiveHandItem(player);
        return pick.stack != null && pick.stack.getItem() instanceof ItemZiplinePulley;
    }

    public static boolean isHoldingReinforcedPulley(Player player) {
        if (player == null) {
            return false;
        }
        HandPick pick = ZiplineOffhandHelper.getActiveHandItem(player);
        return pick.stack != null && pick.stack.getItem() instanceof ItemZiplinePulley
            && ((ItemZiplinePulley) pick.stack.getItem()).isReinforced();
    }

    public static boolean isHoldingDoublePulley(Player player) {
        if (player == null) {
            return false;
        }
        HandPick pick = ZiplineOffhandHelper.getActiveHandItem(player);
        return pick.stack != null && pick.stack.getItem() instanceof ItemZiplinePulley
            && ((ItemZiplinePulley) pick.stack.getItem()).isDoubleCarrier();
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley) {
        HandPick pick = usingPulley ? ZiplineOffhandHelper.getActiveHandItem(player) : new HandPick(null, false);
        int mainSlot = (player != null && player.inventory != null) ? player.inventory.getCurrentItemIndex() : -1;
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley,
            usingPulley && isHoldingReinforcedPulley(player),
            usingPulley && isHoldingDoublePulley(player),
            false, 0,
            pick.stack, pick.fromOffhand, mainSlot,
            EntityZiplineCargo.CARGO_EMPTY, null, null, false, false
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean fromParkedCargo,
                                    int parkedPulleyDamage) {
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley, reinforced, false, fromParkedCargo, parkedPulleyDamage
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean doubleCarrier, boolean fromParkedCargo,
                                    int parkedPulleyDamage) {
        HandPick pick = (usingPulley && !fromParkedCargo) ? ZiplineOffhandHelper.getActiveHandItem(player) : new HandPick(null, false);
        int mainSlot = (player != null && player.inventory != null) ? player.inventory.getCurrentItemIndex() : -1;
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley, reinforced, doubleCarrier, fromParkedCargo, parkedPulleyDamage,
            pick.stack, pick.fromOffhand, mainSlot,
            EntityZiplineCargo.CARGO_EMPTY, null, null, false, false
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean doubleCarrier, boolean fromParkedCargo,
                                    int parkedPulleyDamage,
                                    ItemStack sourcePulleyStack,
                                    boolean fromOffhand,
                                    int originMainSlot) {
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley, reinforced, doubleCarrier, fromParkedCargo, parkedPulleyDamage,
            sourcePulleyStack, fromOffhand, originMainSlot,
            EntityZiplineCargo.CARGO_EMPTY, null, null, false, false
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean doubleCarrier, boolean fromParkedCargo,
                                    int parkedPulleyDamage,
                                    ItemStack sourcePulleyStack,
                                    boolean fromOffhand,
                                    int originMainSlot,
                                    int carriedCargoType,
                                    ItemStack carriedDisplayStack,
                                    ItemStack[] carriedChestItems,
                                    boolean carriedOnRear) {
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley, reinforced, doubleCarrier, fromParkedCargo, parkedPulleyDamage,
            sourcePulleyStack, fromOffhand, originMainSlot,
            carriedCargoType, carriedDisplayStack, carriedChestItems, carriedOnRear, false
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean doubleCarrier, boolean fromParkedCargo,
                                    int parkedPulleyDamage,
                                    ItemStack sourcePulleyStack,
                                    boolean fromOffhand,
                                    int originMainSlot,
                                    int carriedCargoType,
                                    ItemStack carriedDisplayStack,
                                    ItemStack[] carriedChestItems,
                                    boolean carriedOnRear,
                                    boolean riderOnRear) {
        return startRide(
            world, player,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress, usingPulley, reinforced, doubleCarrier, fromParkedCargo, parkedPulleyDamage,
            sourcePulleyStack, fromOffhand, originMainSlot,
            carriedCargoType, carriedDisplayStack, carriedChestItems, carriedOnRear, riderOnRear, false
        );
    }

    public static boolean startRide(World world, Player player,
                                    int startBX, int startBY, int startBZ,
                                    int endBX, int endBY, int endBZ,
                                    int slotA, int slotB, int tension,
                                    double initialProgress, boolean usingPulley,
                                    boolean reinforced, boolean doubleCarrier, boolean fromParkedCargo,
                                    int parkedPulleyDamage,
                                    ItemStack sourcePulleyStack,
                                    boolean fromOffhand,
                                    int originMainSlot,
                                    int carriedCargoType,
                                    ItemStack carriedDisplayStack,
                                    ItemStack[] carriedChestItems,
                                    boolean carriedOnRear,
                                    boolean riderOnRear,
                                    boolean carried3D) {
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

        ItemStack boundCopy = null;
        if (usingPulley && !fromParkedCargo && player.gamemode.consumeBlocks() && sourcePulleyStack != null) {
            boundCopy = sourcePulleyStack.copy();
            boundCopy.stackSize = 1;
            sourcePulleyStack.stackSize--;
            if (sourcePulleyStack.stackSize <= 0) {
                ZiplineOffhandHelper.clearHandSlot(player, fromOffhand, originMainSlot);
            }
        }

        EntityZiplineTrolley trolley = new EntityZiplineTrolley(
            world,
            startBX, startBY, startBZ,
            endBX, endBY, endBZ,
            slotA, slotB, tension,
            initialProgress,
            initSpeed,
            usingPulley,
            reinforced,
            doubleCarrier,
            fromParkedCargo,
            parkedPulleyDamage,
            boundCopy,
            fromOffhand,
            originMainSlot,
            carriedCargoType,
            carriedDisplayStack,
            carriedChestItems,
            carriedOnRear,
            riderOnRear,
            carried3D
        );
        world.entityJoinedWorld(trolley);
        player.startRiding(trolley);
        trolley.positionRider();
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
