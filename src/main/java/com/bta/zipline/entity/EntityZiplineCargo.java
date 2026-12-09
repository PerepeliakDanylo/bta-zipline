package com.bta.zipline.entity;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.ZiplineOffhandHelper.HandPick;
import com.bta.zipline.ZiplineRideHelper;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import com.bta.zipline.network.PacketZiplinePull;
import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.BlockLogicButton;
import net.minecraft.core.block.BlockLogicChest;
import net.minecraft.core.block.BlockLogicCobweb;
import net.minecraft.core.block.BlockLogicDoor;
import net.minecraft.core.block.BlockLogicFence;
import net.minecraft.core.block.BlockLogicFenceGate;
import net.minecraft.core.block.BlockLogicFenceThin;
import net.minecraft.core.block.BlockLogicFlower;
import net.minecraft.core.block.BlockLogicLadder;
import net.minecraft.core.block.BlockLogicLanternFirefly;
import net.minecraft.core.block.BlockLogicLayerBase;
import net.minecraft.core.block.BlockLogicLever;
import net.minecraft.core.block.BlockLogicPressurePlate;
import net.minecraft.core.block.BlockLogicRail;
import net.minecraft.core.block.BlockLogicRedstone;
import net.minecraft.core.block.BlockLogicSaplingBase;
import net.minecraft.core.block.BlockLogicSign;
import net.minecraft.core.block.BlockLogicSlab;
import net.minecraft.core.block.BlockLogicTallGrass;
import net.minecraft.core.block.BlockLogicTorch;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.animal.MobFireflyCluster;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemPlaceable;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.item.block.ItemBlock;
import net.minecraft.core.player.inventory.InventorySorter;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.player.inventory.container.ContainerCompound;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;

import java.lang.reflect.Field;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class EntityZiplineCargo extends Entity implements Container {
    public static final int STATE_PARKED = 0;
    public static final int STATE_MOVING = 1;

    public static final int CARGO_EMPTY = 0;
    public static final int CARGO_CHEST = 1;
    public static final int CARGO_ITEM = 2;

    private static final int DATA_START_X = 16;
    private static final int DATA_START_Y = 17;
    private static final int DATA_START_Z = 18;
    private static final int DATA_END_X = 19;
    private static final int DATA_END_Y = 20;
    private static final int DATA_END_Z = 21;
    private static final int DATA_PROGRESS = 22;
    private static final int DATA_SPEED = 23;
    private static final int DATA_FLAGS = 24;
    private static final int DATA_FACING = 25;
    private static final int DATA_DISPLAY_ITEM = 26;
    private static final int DATA_SIDESTEP = 27;
    private static final int DATA_DISPLAY_ITEM_2 = 28;
    private static final int DATA_FACING_2 = 29;
    private static final int DATA_PULLER_ID = 30;

    private int startBX;
    private int startBY;
    private int startBZ;
    private int endBX;
    private int endBY;
    private int endBZ;
    private int slotA = -1;
    private int slotB = -1;
    private int tension = ZiplineMath.TENSION_NORMAL;

    private int state = STATE_PARKED;
    private int cargoType = CARGO_EMPTY;
    private int cargoType2 = CARGO_EMPTY;
    private boolean reinforced = false;
    private boolean doubleCarrier = false;
    private int pulleyDamage = 0;
    private float cargoFacingYaw = 0.0f;
    private float cargoFacingYaw2 = 0.0f;
    private double progress;
    private double targetProgress = -1.0;
    private double launchProgress = 0.0;
    private double speed;
    private double totalLength = 1.0;

    private float sidestep = 0.0f;
    private float prevSidestep = 0.0f;
    private float targetSidestep = 0.0f;
    private float lockedSidestepSign = 0.0f;

    private ItemStack displayStack;
    private ItemStack displayStack2;
    private final ItemStack[] chestItems = new ItemStack[27];
    private final ItemStack[] chestItems2 = new ItemStack[27];
    private boolean mergedDoubleChest = false;
    private boolean midCableParked = false;
    private boolean cargo3D = false;
    private boolean cargo3D2 = false;

    private String pullingPlayerName = null;
    private byte pullAction = PacketZiplinePull.ACTION_STOP;
    private int pullHeartbeatTick = -100;
    private boolean beingPulled = false;
    private int pullerEntityId = -1;
    private double magnetVel = 0.0;
    private double lockedHoldDir = 0.0;
    private byte activeHoldMode = PacketZiplinePull.ACTION_STOP;
    private int magnetSoundCooldown = 0;
    // The held pulley is pressed against its anchor-side limit (one dull click when it gets there, not every tick)
    private boolean holdAtLimit = false;

    private int lastSyncedDisp1Id = -1;
    private int lastSyncedDisp1Count = -1;
    private int lastSyncedDisp1Meta = -1;
    private int lastSyncedDisp2Id = -1;
    private int lastSyncedDisp2Count = -1;
    private int lastSyncedDisp2Meta = -1;

    private int dispatchArmTick = -100;
    private int anchorCheckCooldown = 0;
    private int soundCooldown = 0;

    // Ticks a pulley stays "pinned" after the magnet pushed it (Push Along): queue layouts treat it as a fixed barrier.
    private int magnetPinTicks = 0;
    // Entity id of the held pulley whose push pinned this one (its release unpins only its own pushes)
    private int magnetPinOwner = -1;
    // After a world load: re-flow this pulley's queue once both anchors are loaded (targetProgress is not saved in NBT).
    private int queueResyncTicks = 0;
    // Saved while a magnet held it: at the post-load re-flow it is let go like a magnet release inside a queue.
    private boolean resyncWasHeld = false;

    public EntityZiplineCargo(World world) {
        super(world);
        this.noPhysics = true;
        this.setSize(0.85f, 1.15f);
        this.heightOffset = 0.95f;
        this.viewScale = 4.0;
    }

    public EntityZiplineCargo(World world,
                              int startBX, int startBY, int startBZ,
                              int endBX, int endBY, int endBZ,
                              int slotA, int slotB, int tension,
                              double initialProgress,
                              boolean reinforced, int pulleyDamage) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, reinforced, false, pulleyDamage);
    }

    public EntityZiplineCargo(World world,
                              int startBX, int startBY, int startBZ,
                              int endBX, int endBY, int endBZ,
                              int slotA, int slotB, int tension,
                              double initialProgress,
                              boolean reinforced, boolean doubleCarrier, int pulleyDamage) {
        this(world);
        this.startBX = startBX;
        this.startBY = startBY;
        this.startBZ = startBZ;
        this.endBX = endBX;
        this.endBY = endBY;
        this.endBZ = endBZ;
        this.slotA = slotA;
        this.slotB = slotB;
        this.tension = ZiplineMath.clampTension(tension);
        this.progress = Math.max(0.004, Math.min(0.98, initialProgress));
        this.state = STATE_PARKED;
        this.cargoType = CARGO_EMPTY;
        this.cargoType2 = CARGO_EMPTY;
        this.reinforced = reinforced;
        this.doubleCarrier = doubleCarrier;
        this.pulleyDamage = reinforced ? 0 : Math.max(0, pulleyDamage);
        this.speed = 0.0;
        recomputeLength();

        double[] pos = getCablePoint(this.progress);
        this.setPos(pos[0], pos[1], pos[2]);
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;

        double[] tan = getCableTangent(this.progress);
        float yaw = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
        this.yRot = yaw;
        this.yRotO = yaw;

        syncDataToClient();
    }

    public int getState() {
        return this.state;
    }

    public int getCargoType() {
        return this.cargoType;
    }

    public int getCargoType2() {
        return this.cargoType2;
    }

    public boolean isReinforced() {
        return this.reinforced;
    }

    public boolean isDoubleCarrier() {
        return this.doubleCarrier;
    }

    public float getCargoFacingYaw() {
        return this.cargoFacingYaw;
    }

    public float getCargoFacingYaw2() {
        return this.cargoFacingYaw2;
    }

    public ItemStack getDisplayStack() {
        return this.displayStack;
    }

    public ItemStack getDisplayStack2() {
        return this.displayStack2;
    }

    public double getCurrentSpeed() {
        return this.speed;
    }

    public float getSidestep(float partialTick) {
        return this.prevSidestep + (this.sidestep - this.prevSidestep) * partialTick;
    }

    public boolean isMergedDoubleChest() {
        return this.mergedDoubleChest && this.doubleCarrier
            && this.cargoType == CARGO_CHEST && this.cargoType2 == CARGO_CHEST;
    }

    public boolean isMidCableParked() {
        return this.midCableParked;
    }

    /**
     * True while a magnet holds this pulley or right after the magnet pushed it. Queue layouts never move a pinned
     * pulley and never place another pulley on top of it.
     */
    public boolean isMagnetPinned() {
        return this.beingPulled || this.magnetPinTicks > 0;
    }

    /** Where this pulley is heading (its re-slot target) or, when settled, where it is. */
    private double effectiveProgress() {
        return (this.targetProgress >= 0.0) ? this.targetProgress : this.progress;
    }

    public boolean isCanonicalOrder() {
        return ZiplineMath.compareBlockPos(this.startBX, this.startBY, this.startBZ, this.endBX, this.endBY, this.endBZ) <= 0;
    }

    public double[] getCanonicalTangent() {
        double[] tan = getCableTangent(this.progress);
        if (!isCanonicalOrder()) {
            return new double[]{-tan[0], -tan[1], -tan[2]};
        }
        return tan;
    }

    public float getCanonicalYawDeg() {
        double[] tan = getCanonicalTangent();
        return (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
    }

    public float getCanonicalPitchDeg() {
        if (this.world == null) {
            return 0.0f;
        }
        double[] tan = getCanonicalTangent();
        return (float) Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, tan[1]))));
    }

    public int getPullerEntityId() {
        return this.pullerEntityId;
    }

    public byte getPullAction() {
        return this.pullAction;
    }

    public double getProgress() {
        return this.progress;
    }

    public double getTotalLength() {
        return this.totalLength;
    }

    public double getAnchorDistanceStart() {
        return this.progress * Math.max(1.0, this.totalLength);
    }

    public float getCablePitchDeg() {
        if (this.world == null) {
            return 0.0f;
        }
        double[] tan = getCableTangent(this.progress);
        return (float) Math.toDegrees(Math.asin(Math.max(-1.0, Math.min(1.0, tan[1]))));
    }

    public boolean matchesCable(int ax, int ay, int az, int bx, int by, int bz) {
        return (this.startBX == ax && this.startBY == ay && this.startBZ == az
                && this.endBX == bx && this.endBY == by && this.endBZ == bz)
            || (this.startBX == bx && this.startBY == by && this.startBZ == bz
                && this.endBX == ax && this.endBY == ay && this.endBZ == az);
    }

    public double progressAlong(int fromX, int fromY, int fromZ) {
        if (this.startBX == fromX && this.startBY == fromY && this.startBZ == fromZ) {
            return this.progress;
        }
        return 1.0 - this.progress;
    }

    public static void syncCableTension(World world, int ax, int ay, int az, int bx, int by, int bz, int newTension) {
        if (world == null || world.isClientSide) {
            return;
        }
        int clamped = ZiplineMath.clampTension(newTension);
        for (EntityZiplineCargo c : findAllCargoOnCable(world, ax, ay, az, bx, by, bz)) {
            c.tension = clamped;
            c.refreshLinkMetadata();
            double[] p = c.getCablePoint(c.progress);
            c.setPos(p[0], p[1], p[2]);
            double[] tan = c.getCableTangent(c.progress);
            c.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
            c.syncDataToClient();
        }
    }

    public static boolean parkNewPulley(World world, Player player,
                                        int ax, int ay, int az,
                                        int bx, int by, int bz,
                                        int slotA, int slotB, int tension) {
        return parkNewPulley(world, player, ax, ay, az, bx, by, bz, slotA, slotB, tension, false, 0);
    }

    public static boolean parkNewPulley(World world, Player player,
                                        int ax, int ay, int az,
                                        int bx, int by, int bz,
                                        int slotA, int slotB, int tension,
                                        boolean reinforced, int pulleyDamage) {
        return parkNewPulley(world, player, ax, ay, az, bx, by, bz, slotA, slotB, tension, reinforced, false, pulleyDamage);
    }

    public static boolean parkNewPulley(World world, Player player,
                                        int ax, int ay, int az,
                                        int bx, int by, int bz,
                                        int slotA, int slotB, int tension,
                                        boolean reinforced, boolean doubleCarrier, int pulleyDamage) {
        if (world == null || world.isClientSide) {
            return false;
        }
        double[] pA = ZiplineMath.attachPoint(world, ax, ay, az, slotA);
        double[] pB = ZiplineMath.attachPoint(world, bx, by, bz, slotB);
        double totalLen = ZiplineMath.distance(pA[0], pA[1], pA[2], pB[0], pB[1], pB[2]);
        if (totalLen < 2.2) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.too_close");
            return false;
        }

        List<EntityZiplineCargo> allOnCable = findAllCargoOnCable(world, ax, ay, az, bx, by, bz);
        int physicalCap = Math.max(1, (int) Math.floor((totalLen - 2.2) / 1.05));
        int effectiveGlobalCap = Math.min(ZiplineConfig.maxTotalCargoPerCable, physicalCap);
        if (allOnCable.size() >= effectiveGlobalCap) {
            ZiplineChat.sendFormatted(player, "message.bta_zipline.cargo_cable_full", effectiveGlobalCap);
            return false;
        }
        // Width-aware room check: double / loaded pulleys need more cable than the flat 1.05-block estimate above.
        double neededLen = 2.0 * 0.76 + 2.0 * halfWidthFor(CARGO_EMPTY, doubleCarrier) + 0.08;
        for (EntityZiplineCargo c : allOnCable) {
            neededLen += 2.0 * halfWidthFor(c) + 0.08;
        }
        for (EntityZiplineTrolley r : findStationaryRidersOnCable(world, ax, ay, az, bx, by, bz)) {
            neededLen += 2.0 * r.getHalfWidth() + 0.08;
        }
        if (neededLen > totalLen + 1.0e-6) {
            ZiplineChat.sendFormatted(player, "message.bta_zipline.cargo_cable_full", allOnCable.size());
            return false;
        }

        List<EntityZiplineCargo> parkedAtStart = findParkedCargoAtEnd(world, ax, ay, az, bx, by, bz);
        if (parkedAtStart.size() >= ZiplineConfig.maxParkedCargo) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_full");
            return false;
        }

        // Front-most placement when sneaking on anchor: place right at front clearance and rebalance existing queue back
        double firstDist = doubleCarrier ? 1.52 : 1.10;
        double initialT = Math.max(0.015, Math.min(0.88, firstDist / Math.max(2.0, totalLen)));
        EntityZiplineCargo cargo = new EntityZiplineCargo(
            world, ax, ay, az, bx, by, bz, slotA, slotB, tension, initialT, reinforced, doubleCarrier, pulleyDamage
        );
        world.entityJoinedWorld(cargo);
        rebalanceParkedSlots(world, ax, ay, az, bx, by, bz, cargo);

        float vol = ZiplineConfig.getEffectiveVolume(0.7f);
        if (vol > 0.001f) {
            world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                cargo.x, cargo.y, cargo.z,
                "bta_zipline:zipline.attach", vol, reinforced ? 1.15f : 1.05f
            );
        }
        ZiplineChat.sendFormatted(player, "message.bta_zipline.cargo_placed", parkedAtStart.size() + 1, ZiplineConfig.maxParkedCargo);
        return true;
    }

    public static void spawnParkedAtFront(World world,
                                          int destX, int destY, int destZ,
                                          int fromX, int fromY, int fromZ,
                                          int destSlot, int fromSlot, int tension,
                                          boolean reinforced, boolean doubleCarrier, int pulleyDamage,
                                          int carriedType, ItemStack carriedDisplay,
                                          ItemStack[] carriedChest, boolean carriedOnRear,
                                          boolean carried3D, double preferredT) {
        if (world == null || world.isClientSide) {
            return;
        }
        double[] pA = ZiplineMath.attachPoint(world, destX, destY, destZ, destSlot);
        double[] pB = ZiplineMath.attachPoint(world, fromX, fromY, fromZ, fromSlot);
        double len = Math.max(2.0, ZiplineMath.distance(pA[0], pA[1], pA[2], pB[0], pB[1], pB[2]));
        double minFrontT = ((doubleCarrier || carriedType != CARGO_EMPTY) ? (doubleCarrier ? 1.52 : 1.38) : 1.10) / len;
        double initT = Math.max(0.015, Math.min(minFrontT, Math.max(minFrontT * 0.85, preferredT)));
        EntityZiplineCargo cargo = new EntityZiplineCargo(
            world, destX, destY, destZ, fromX, fromY, fromZ, destSlot, fromSlot, tension, initT, reinforced, doubleCarrier, pulleyDamage
        );
        cargo.applyCarriedCargo(carriedType, carriedDisplay, carriedChest, carriedOnRear, carried3D);
        world.entityJoinedWorld(cargo);
        rebalanceParkedSlots(world, destX, destY, destZ, fromX, fromY, fromZ, cargo);
    }

    public static void parkRiderPulleyMidCable(World world,
                                                int startBX, int startBY, int startBZ,
                                                int endBX, int endBY, int endBZ,
                                                int slotA, int slotB, int tension,
                                                double progress,
                                                boolean reinforced, boolean doubleCarrier, int pulleyDamage,
                                                int carriedType, ItemStack carriedDisplay,
                                                ItemStack[] carriedChest, boolean carriedOnRear,
                                                boolean carried3D) {
        if (world == null || world.isClientSide) {
            return;
        }
        EntityZiplineCargo cargo = new EntityZiplineCargo(
            world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            Math.max(0.02, Math.min(0.98, progress)), reinforced, doubleCarrier, pulleyDamage
        );
        cargo.state = STATE_PARKED;
        cargo.midCableParked = true;
        cargo.applyCarriedCargo(carriedType, carriedDisplay, carriedChest, carriedOnRear, carried3D);
        cargo.syncDataToClient();
        world.entityJoinedWorld(cargo);
        separateOverlappingParked(world, startBX, startBY, startBZ, endBX, endBY, endBZ);
    }

    public static void spawnReturningPulley(World world,
                                            int startBX, int startBY, int startBZ,
                                            int endBX, int endBY, int endBZ,
                                            int slotA, int slotB, int tension,
                                            double progress, double speed,
                                            boolean reinforced, boolean doubleCarrier, int pulleyDamage,
                                            int carriedType, ItemStack carriedDisplay,
                                            ItemStack[] carriedChest, boolean carriedOnRear,
                                            boolean carried3D) {
        if (world == null || world.isClientSide) {
            return;
        }
        EntityZiplineCargo cargo = new EntityZiplineCargo(
            world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            Math.max(0.03, Math.min(0.95, progress)), reinforced, doubleCarrier, pulleyDamage
        );
        cargo.applyCarriedCargo(carriedType, carriedDisplay, carriedChest, carriedOnRear, carried3D);
        cargo.state = STATE_MOVING;
        cargo.launchProgress = cargo.progress;
        cargo.speed = Math.max(0.10, speed);
        cargo.syncDataToClient();
        world.entityJoinedWorld(cargo);
    }

    public static void releaseRiderPulley(World world,
                                          int startBX, int startBY, int startBZ,
                                          int endBX, int endBY, int endBZ,
                                          int slotA, int slotB, int tension,
                                          double progress, double speed,
                                          boolean reinforced, boolean doubleCarrier, int pulleyDamage,
                                          int carriedType, ItemStack carriedDisplay,
                                          ItemStack[] carriedChest, boolean carriedOnRear,
                                          boolean carried3D) {
        if (world == null || world.isClientSide) {
            return;
        }
        double[] pA = ZiplineMath.attachPoint(world, startBX, startBY, startBZ, slotA);
        double[] pB = ZiplineMath.attachPoint(world, endBX, endBY, endBZ, slotB);
        double totalLen = Math.max(1.0, ZiplineMath.distance(pA[0], pA[1], pA[2], pB[0], pB[1], pB[2]));
        double destTailDist = getDestinationTailDistance(
            world, endBX, endBY, endBZ, startBX, startBY, startBZ,
            totalLen, halfWidthFor(carriedType, doubleCarrier)
        );
        double distFromDest = (1.0 - progress) * totalLen;
        if (distFromDest <= destTailDist + 0.35) {
            double reverseT = Math.max(0.015, Math.min(0.95, 1.0 - progress));
            EntityZiplineCargo cargo = new EntityZiplineCargo(
                world, endBX, endBY, endBZ, startBX, startBY, startBZ,
                slotB, slotA, tension, reverseT, reinforced, doubleCarrier, pulleyDamage
            );
            cargo.applyCarriedCargo(carriedType, carriedDisplay, carriedChest, carriedOnRear, carried3D);
            cargo.syncDataToClient();
            world.entityJoinedWorld(cargo);
            rebalanceParkedSlots(world, endBX, endBY, endBZ, startBX, startBY, startBZ);
            return;
        }
        spawnReturningPulley(
            world, startBX, startBY, startBZ, endBX, endBY, endBZ,
            slotA, slotB, tension, progress, speed, reinforced, doubleCarrier, pulleyDamage,
            carriedType, carriedDisplay, carriedChest, carriedOnRear, carried3D
        );
    }

    private void applyCarriedCargo(int carriedType, ItemStack carriedDisplay, ItemStack[] carriedChest, boolean onRear, boolean carried3D) {
        if (!this.doubleCarrier || carriedType == CARGO_EMPTY) {
            return;
        }
        float canonicalYaw = getCanonicalYawDeg();
        if (!onRear) {
            this.cargoType = carriedType;
            this.displayStack = carriedDisplay != null ? carriedDisplay.copy() : null;
            this.cargoFacingYaw = (carriedType == CARGO_CHEST) ? computeChestPerpYaw(canonicalYaw, true) : canonicalYaw;
            this.cargo3D = (carriedType == CARGO_ITEM) && carried3D;
            if (carriedType == CARGO_CHEST && carriedChest != null) {
                for (int i = 0; i < Math.min(27, carriedChest.length); i++) {
                    this.chestItems[i] = carriedChest[i] != null ? carriedChest[i].copy() : null;
                }
            }
        } else {
            this.cargoType2 = carriedType;
            this.displayStack2 = carriedDisplay != null ? carriedDisplay.copy() : null;
            this.cargoFacingYaw2 = (carriedType == CARGO_CHEST) ? computeChestPerpYaw(canonicalYaw, true) : canonicalYaw;
            this.cargo3D2 = (carriedType == CARGO_ITEM) && carried3D;
            if (carriedType == CARGO_CHEST && carriedChest != null) {
                for (int i = 0; i < Math.min(27, carriedChest.length); i++) {
                    this.chestItems2[i] = carriedChest[i] != null ? carriedChest[i].copy() : null;
                }
            }
        }
        syncDataToClient();
    }

    private static List<EntityZiplineCargo> findAllCargoOnCable(World world,
                                                                int ax, int ay, int az,
                                                                int bx, int by, int bz) {
        List<EntityZiplineCargo> result = new ArrayList<>();
        if (world == null) {
            return result;
        }
        double span = Math.max(8.0, ZiplineConfig.maxCableLength + 10.0);
        AABB box = AABB.getTemporaryBB(
            Math.min(ax, bx) - span, Math.min(ay, by) - 16.0, Math.min(az, bz) - span,
            Math.max(ax, bx) + span, Math.max(ay, by) + 16.0, Math.max(az, bz) + span
        );
        List<EntityZiplineCargo> nearby = world.getEntitiesWithinAABB(EntityZiplineCargo.class, box);
        for (EntityZiplineCargo c : nearby) {
            if (c != null && !c.removed && c.matchesCable(ax, ay, az, bx, by, bz)) {
                result.add(c);
            }
        }
        return result;
    }

    public static List<EntityZiplineCargo> findParkedCargoAtEnd(World world,
                                                                  int ax, int ay, int az,
                                                                  int bx, int by, int bz) {
        List<EntityZiplineCargo> result = new ArrayList<>();
        if (world == null) {
            return result;
        }
        double span = Math.max(8.0, ZiplineConfig.maxCableLength + 10.0);
        AABB box = AABB.getTemporaryBB(
            Math.min(ax, bx) - span, Math.min(ay, by) - 16.0, Math.min(az, bz) - span,
            Math.max(ax, bx) + span, Math.max(ay, by) + 16.0, Math.max(az, bz) + span
        );
        List<EntityZiplineCargo> nearby = world.getEntitiesWithinAABB(EntityZiplineCargo.class, box);
        for (EntityZiplineCargo c : nearby) {
            if (c == null || c.removed || c.state != STATE_PARKED || c.midCableParked) continue;
            if (c.startBX == ax && c.startBY == ay && c.startBZ == az
                    && c.endBX == bx && c.endBY == by && c.endBZ == bz) {
                result.add(c);
            }
        }
        // Order by where each pulley is heading: a queue that is still re-flowing (e.g. right after a magnet swap)
        // keeps its intended order instead of flip-flopping on the current, mid-animation positions.
        result.sort(Comparator.comparingDouble((EntityZiplineCargo c) -> c.effectiveProgress()).thenComparingInt(c -> c.id));
        return result;
    }

    public static double halfWidthFor(EntityZiplineCargo cargo) {
        return halfWidthFor(cargo.cargoType, cargo.doubleCarrier);
    }

    public static double halfWidthFor(int cargoType, boolean doubleCarrier) {
        if (doubleCarrier) return 0.86;
        if (cargoType == CARGO_CHEST) return 0.64;
        if (cargoType == CARGO_ITEM) return 0.54;
        return 0.34;
    }

    public boolean isCargo3D() {
        return this.cargo3D;
    }

    public boolean isCargo3D2() {
        return this.cargo3D2;
    }

    public static boolean isFireflyLanternStack(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemPlaceable)) {
            return false;
        }
        Block<?> block = ((ItemPlaceable) stack.getItem()).blockToPlace;
        return block != null && block.getLogic() instanceof BlockLogicLanternFirefly;
    }

    public static String getFireflyParticleName(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemPlaceable)) {
            return null;
        }
        Block<?> block = ((ItemPlaceable) stack.getItem()).blockToPlace;
        if (block == Blocks.LANTERN_FIREFLY_GREEN) {
            return MobFireflyCluster.FireflyColor.GREEN.getParticleName();
        }
        if (block == Blocks.LANTERN_FIREFLY_BLUE) {
            return MobFireflyCluster.FireflyColor.BLUE.getParticleName();
        }
        if (block == Blocks.LANTERN_FIREFLY_ORANGE) {
            return MobFireflyCluster.FireflyColor.ORANGE.getParticleName();
        }
        if (block == Blocks.LANTERN_FIREFLY_RED) {
            return MobFireflyCluster.FireflyColor.RED.getParticleName();
        }
        if (block != null && block.getLogic() instanceof BlockLogicLanternFirefly) {
            try {
                Field f = BlockLogicLanternFirefly.class.getDeclaredField("color");
                f.setAccessible(true);
                Object col = f.get(block.getLogic());
                if (col instanceof MobFireflyCluster.FireflyColor) {
                    return ((MobFireflyCluster.FireflyColor) col).getParticleName();
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static double getDestinationTailDistance(World world,
                                                     int destX, int destY, int destZ,
                                                     int fromX, int fromY, int fromZ,
                                                     double totalLen,
                                                     double myHalfWidth) {
        double len = Math.max(2.0, totalLen);
        double best = myHalfWidth <= 0.36 ? 1.10 : (myHalfWidth > 0.72 ? 1.56 : 1.38);
        List<double[]> blockers = new ArrayList<>();
        for (EntityZiplineCargo c : findAllCargoOnCable(world, destX, destY, destZ, fromX, fromY, fromZ)) {
            if (c == null || c.removed || c.state != STATE_PARKED) continue;
            // A pulley held / just pushed by a magnet is physically there: it blocks like a mid-cable pulley
            boolean pinned = c.isMagnetPinned();
            boolean nativeDestQueue = !pinned && !c.midCableParked
                && c.startBX == destX && c.startBY == destY && c.startBZ == destZ
                && c.endBX == fromX && c.endBY == fromY && c.endBZ == fromZ;
            if (!nativeDestQueue && !c.midCableParked && !pinned) continue;
            double effT = c.effectiveProgress();
            double tFromDest = (c.startBX == destX && c.startBY == destY && c.startBZ == destZ) ? effT : (1.0 - effT);
            blockers.add(new double[]{tFromDest * len, halfWidthFor(c), nativeDestQueue ? 1.0 : 0.0});
        }
        for (EntityZiplineTrolley r : findStationaryRidersOnCable(world, destX, destY, destZ, fromX, fromY, fromZ)) {
            blockers.add(new double[]{r.getCenterProgressAlong(destX, destY, destZ) * len, r.getHalfWidth(), 0.0});
        }
        blockers.sort(Comparator.comparingDouble(b -> b[0]));
        for (double[] b : blockers) {
            double dist = b[0];
            double hw = b[1];
            boolean isNativeQueue = b[2] > 0.5;
            if (isNativeQueue || dist < best + 2.2) {
                best = Math.max(best, dist + hw + myHalfWidth + 0.08);
            }
        }
        return best;
    }

    private static List<EntityZiplineTrolley> findStationaryRidersOnCable(World world,
                                                                           int ax, int ay, int az,
                                                                           int bx, int by, int bz) {
        List<EntityZiplineTrolley> result = new ArrayList<>();
        if (world == null) {
            return result;
        }
        double span = Math.max(8.0, ZiplineConfig.maxCableLength + 10.0);
        AABB box = AABB.getTemporaryBB(
            Math.min(ax, bx) - span, Math.min(ay, by) - 16.0, Math.min(az, bz) - span,
            Math.max(ax, bx) + span, Math.max(ay, by) + 16.0, Math.max(az, bz) + span
        );
        List<EntityZiplineTrolley> nearby = world.getEntitiesWithinAABB(EntityZiplineTrolley.class, box);
        for (EntityZiplineTrolley t : nearby) {
            if (t != null && !t.removed && t.isStopped() && t.matchesCable(ax, ay, az, bx, by, bz)) {
                result.add(t);
            }
        }
        return result;
    }

    public static void rebalanceParkedSlots(World world, int ax, int ay, int az, int bx, int by, int bz) {
        rebalanceParkedSlots(world, ax, ay, az, bx, by, bz, null);
    }

    public static void rebalanceParkedSlots(World world, int ax, int ay, int az, int bx, int by, int bz,
                                            EntityZiplineCargo priorityFront) {
        if (world == null || world.isClientSide) {
            return;
        }
        List<EntityZiplineCargo> parked = findParkedCargoAtEnd(world, ax, ay, az, bx, by, bz);
        // Magnet-pinned pulleys keep their place: they are laid out around as barriers, never moved
        parked.removeIf(EntityZiplineCargo::isMagnetPinned);
        if (priorityFront != null && parked.remove(priorityFront)) {
            parked.add(0, priorityFront);
        }
        layoutQueue(world, ax, ay, az, bx, by, bz, parked, priorityFront);
    }

    /** Barriers along the cable measured from anchor (ax, ay, az): {distance, halfWidth}, sorted by distance. */
    private static List<double[]> collectQueueBarriers(World world, int ax, int ay, int az, int bx, int by, int bz,
                                                       double len) {
        List<double[]> out = new ArrayList<>();
        for (EntityZiplineTrolley r : findStationaryRidersOnCable(world, ax, ay, az, bx, by, bz)) {
            out.add(new double[]{r.getCenterProgressAlong(ax, ay, az) * len, r.getHalfWidth()});
        }
        for (EntityZiplineCargo c : findAllCargoOnCable(world, ax, ay, az, bx, by, bz)) {
            if (c.state == STATE_PARKED && c.isMagnetPinned()) {
                out.add(new double[]{c.progressAlong(ax, ay, az) * len, halfWidthFor(c)});
            }
        }
        out.sort(Comparator.comparingDouble(b -> b[0]));
        return out;
    }

    /**
     * Assigns queue slots at anchor (ax, ay, az) in exactly the given order (index 0 = next to the anchor), keeping
     * clear of stopped riders and magnet-pinned pulleys, then resolves any remaining overlap on the whole cable.
     */
    private static void layoutQueue(World world, int ax, int ay, int az, int bx, int by, int bz,
                                    List<EntityZiplineCargo> parked, EntityZiplineCargo priorityFront) {
        if (parked.isEmpty()) {
            separateOverlappingParked(world, ax, ay, az, bx, by, bz, priorityFront);
            return;
        }
        EntityZiplineCargo first = parked.get(0);
        first.recomputeLength();
        double totalLen = Math.max(2.0, first.totalLength);

        // Preserve space for any queue parked at the opposite anchor too
        List<EntityZiplineCargo> oppositeParked = findParkedCargoAtEnd(world, bx, by, bz, ax, ay, az);
        double oppositeReserved = 1.10;
        if (!oppositeParked.isEmpty()) {
            EntityZiplineCargo oppLast = oppositeParked.get(oppositeParked.size() - 1);
            oppositeReserved = oppLast.effectiveProgress() * totalLen + halfWidthFor(oppLast) + 0.45;
        }
        double maxAllowedDist = Math.max(1.4, totalLen - oppositeReserved);

        double[] idealDist = new double[parked.size()];
        double firstDist = (first.doubleCarrier || first.cargoType != CARGO_EMPTY) ? (first.doubleCarrier ? 1.52 : 1.38) : 1.10;
        idealDist[0] = Math.min(firstDist, maxAllowedDist);
        for (int i = 1; i < parked.size(); i++) {
            double prevHalf = halfWidthFor(parked.get(i - 1));
            double currHalf = halfWidthFor(parked.get(i));
            idealDist[i] = idealDist[i - 1] + prevHalf + currHalf + 0.08;
        }

        List<double[]> barriers = collectQueueBarriers(world, ax, ay, az, bx, by, bz, totalLen);
        for (double[] barrier : barriers) {
            double rDist = barrier[0];
            double queueReach = idealDist[idealDist.length - 1] + 2.5;
            if (rDist < Math.max(5.5, queueReach)) {
                double rHalf = barrier[1];
                for (int i = 0; i < parked.size(); i++) {
                    double currHalf = halfWidthFor(parked.get(i));
                    if (idealDist[i] - currHalf < rDist + rHalf + 0.08
                            && idealDist[i] + currHalf > rDist - rHalf - 0.08) {
                        idealDist[i] = Math.min(maxAllowedDist, rDist + rHalf + currHalf + 0.08);
                        for (int j = i + 1; j < parked.size(); j++) {
                            double req = halfWidthFor(parked.get(j - 1)) + halfWidthFor(parked.get(j)) + 0.08;
                            idealDist[j] = Math.max(idealDist[j], idealDist[j - 1] + req);
                        }
                    }
                }
            }
        }

        if (idealDist[idealDist.length - 1] > maxAllowedDist && idealDist.length > 1) {
            double availableSpan = Math.max(0.4, maxAllowedDist - idealDist[0]);
            double rawSpan = Math.max(0.4, idealDist[idealDist.length - 1] - idealDist[0]);
            double scale = availableSpan / rawSpan;
            for (int i = 1; i < idealDist.length; i++) {
                idealDist[i] = idealDist[0] + (idealDist[i] - idealDist[0]) * scale;
            }
        }

        for (int i = 0; i < parked.size(); i++) {
            EntityZiplineCargo c = parked.get(i);
            c.targetProgress = Math.max(0.008, Math.min(0.95, idealDist[i] / totalLen));
        }
        separateOverlappingParked(world, ax, ay, az, bx, by, bz, priorityFront);
    }

    public static void separateOverlappingParked(World world, int ax, int ay, int az, int bx, int by, int bz) {
        separateOverlappingParked(world, ax, ay, az, bx, by, bz, null);
    }

    private static double canonicalSortKey(EntityZiplineCargo c, int minX, int minY, int minZ,
                                           double len, EntityZiplineCargo priorityFront) {
        double effT = (c.targetProgress >= 0.0) ? c.targetProgress : c.progress;
        boolean atMin = (c.startBX == minX && c.startBY == minY && c.startBZ == minZ);
        double canon = atMin ? effT : (1.0 - effT);
        if (c == priorityFront) {
            canon += (atMin ? -0.15 : 0.15) / len;
        }
        return canon;
    }

    public static void separateOverlappingParked(World world, int ax, int ay, int az, int bx, int by, int bz,
                                                 EntityZiplineCargo priorityFront) {
        if (world == null || world.isClientSide) {
            return;
        }
        List<EntityZiplineCargo> all = findAllCargoOnCable(world, ax, ay, az, bx, by, bz);
        List<EntityZiplineCargo> parked = new ArrayList<>();
        List<EntityZiplineCargo> pinned = new ArrayList<>();
        for (EntityZiplineCargo c : all) {
            if (c == null || c.removed || c.state != STATE_PARKED) {
                continue;
            }
            if (c.isMagnetPinned()) {
                pinned.add(c);
            } else {
                parked.add(c);
            }
        }
        List<EntityZiplineTrolley> riders = findStationaryRidersOnCable(world, ax, ay, az, bx, by, bz);
        if (parked.isEmpty() || (parked.size() < 2 && riders.isEmpty() && pinned.isEmpty())) {
            return;
        }
        boolean aSmaller = ZiplineMath.compareBlockPos(ax, ay, az, bx, by, bz) <= 0;
        final int minX = aSmaller ? ax : bx;
        final int minY = aSmaller ? ay : by;
        final int minZ = aSmaller ? az : bz;
        final int maxX = aSmaller ? bx : ax;
        final int maxY = aSmaller ? by : ay;
        final int maxZ = aSmaller ? bz : az;

        parked.get(0).recomputeLength();
        final double len = Math.max(2.0, parked.get(0).totalLength);
        parked.sort(Comparator.comparingDouble((EntityZiplineCargo c) -> canonicalSortKey(c, minX, minY, minZ, len, priorityFront))
            .thenComparingInt(c -> c.id));

        int n = parked.size();
        double[] effT = new double[n];
        double[] pos = new double[n];
        double[] hw = new double[n];
        double[] minPos = new double[n];
        double[] maxPos = new double[n];
        boolean[] fromMaxAnchor = new boolean[n];
        for (int i = 0; i < n; i++) {
            EntityZiplineCargo c = parked.get(i);
            fromMaxAnchor[i] = (c.startBX == maxX && c.startBY == maxY && c.startBZ == maxZ);
            effT[i] = (c.targetProgress >= 0.0) ? c.targetProgress : c.progress;
            double canonEff = fromMaxAnchor[i] ? (1.0 - effT[i]) : effT[i];
            pos[i] = canonEff * len;
            hw[i] = halfWidthFor(c);
            double minClear = c.doubleCarrier ? (hw[i] + 0.66) : (hw[i] + 0.58);
            minPos[i] = Math.min(len * 0.45, minClear);
            maxPos[i] = Math.max(len * 0.55, len - minClear);
            pos[i] = Math.max(minPos[i], Math.min(maxPos[i], pos[i]));
        }

        // Fixed barriers: stopped riders + magnet-pinned pulleys (held or just pushed). This solver never moves them.
        List<double[]> bars = new ArrayList<>();
        for (EntityZiplineTrolley r : riders) {
            bars.add(new double[]{r.getCenterProgressAlong(minX, minY, minZ) * len, r.getHalfWidth()});
        }
        for (EntityZiplineCargo pc : pinned) {
            bars.add(new double[]{pc.progressAlong(minX, minY, minZ) * len, halfWidthFor(pc)});
        }
        bars.sort(Comparator.comparingDouble(b -> b[0]));
        double[] rPos = new double[bars.size()];
        double[] rHalf = new double[bars.size()];
        for (int bi = 0; bi < bars.size(); bi++) {
            rPos[bi] = bars.get(bi)[0];
            rHalf[bi] = bars.get(bi)[1];
        }

        boolean needsFix = false;
        for (int i = 1; i < n && !needsFix; i++) {
            double reqGap = hw[i - 1] + hw[i] + 0.08;
            if (pos[i] - pos[i - 1] < reqGap - 0.03) {
                needsFix = true;
            }
        }
        for (int i = 0; i < n && !needsFix; i++) {
            for (int k = 0; k < rPos.length; k++) {
                if (Math.abs(pos[i] - rPos[k]) < hw[i] + rHalf[k] + 0.04) {
                    needsFix = true;
                    break;
                }
            }
        }
        if (!needsFix) {
            return;
        }

        int numRiders = rPos.length;
        int[][] side = new int[n][numRiders];
        for (int k = 0; k < numRiders; k++) {
            int leftCount = 0;
            double leftPack = 0.0;
            for (int i = 0; i < n; i++) {
                if (pos[i] >= rPos[k] - 0.05) {
                    break;
                }
                double cand = (i == 0) ? minPos[0] : (leftPack + hw[i - 1] + hw[i] + 0.08);
                if (cand <= rPos[k] - (hw[i] + rHalf[k] + 0.08) + 1.0e-6) {
                    leftPack = cand;
                    leftCount = i + 1;
                } else {
                    break;
                }
            }
            int rightFit = 0;
            double rightPack = 0.0;
            for (int i = n - 1; i >= leftCount; i--) {
                double cand = (i == n - 1) ? maxPos[n - 1] : (rightPack - hw[i + 1] - hw[i] - 0.08);
                if (cand >= rPos[k] + (hw[i] + rHalf[k] + 0.08) - 1.0e-6) {
                    rightPack = cand;
                    rightFit++;
                } else {
                    break;
                }
            }
            int split = n - rightFit;
            for (int i = 0; i < n; i++) {
                side[i][k] = (i < split) ? -1 : 1;
            }
        }

        for (int i = 0; i < n; i++) {
            clampAgainstRiders(i, pos, hw, minPos, maxPos, rPos, rHalf, side[i]);
        }

        for (int pass = 0; pass < 8; pass++) {
            for (int i = n - 2; i >= 0; i--) {
                double reqGap = hw[i] + hw[i + 1] + 0.08;
                if (pos[i] > pos[i + 1] - reqGap) {
                    pos[i] = pos[i + 1] - reqGap;
                    clampAgainstRiders(i, pos, hw, minPos, maxPos, rPos, rHalf, side[i]);
                }
            }
            for (int i = 1; i < n; i++) {
                double reqGap = hw[i - 1] + hw[i] + 0.08;
                if (pos[i] < pos[i - 1] + reqGap) {
                    pos[i] = pos[i - 1] + reqGap;
                    clampAgainstRiders(i, pos, hw, minPos, maxPos, rPos, rHalf, side[i]);
                }
            }
            for (int i = 0; i < n; i++) {
                clampAgainstRiders(i, pos, hw, minPos, maxPos, rPos, rHalf, side[i]);
            }
        }

        for (int i = 0; i < n; i++) {
            EntityZiplineCargo c = parked.get(i);
            double canonicalT = Math.max(0.008, Math.min(0.992, pos[i] / len));
            double newT = fromMaxAnchor[i] ? (1.0 - canonicalT) : canonicalT;
            if (Math.abs(newT - effT[i]) * len > 0.025) {
                c.targetProgress = newT;
            }
        }
    }

    private static void clampAgainstRiders(int i, double[] pos, double[] hw, double[] minPos, double[] maxPos,
                                           double[] rPos, double[] rHalf, int[] itemSides) {
        for (int k = 0; k < rPos.length; k++) {
            double req = hw[i] + rHalf[k] + 0.08;
            if (itemSides[k] == -1) {
                pos[i] = Math.min(pos[i], rPos[k] - req);
            } else if (itemSides[k] == 1) {
                pos[i] = Math.max(pos[i], rPos[k] + req);
            }
        }
        pos[i] = Math.max(minPos[i], Math.min(maxPos[i], pos[i]));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_START_X, 0, Integer.class);
        this.entityData.define(DATA_START_Y, 0, Integer.class);
        this.entityData.define(DATA_START_Z, 0, Integer.class);
        this.entityData.define(DATA_END_X, 0, Integer.class);
        this.entityData.define(DATA_END_Y, 0, Integer.class);
        this.entityData.define(DATA_END_Z, 0, Integer.class);
        this.entityData.define(DATA_PROGRESS, 0, Integer.class);
        this.entityData.define(DATA_SPEED, 0, Integer.class);
        this.entityData.define(DATA_FLAGS, 0, Integer.class);
        this.entityData.define(DATA_FACING, 0, Integer.class);
        this.entityData.define(DATA_DISPLAY_ITEM, null, ItemStack.class);
        this.entityData.define(DATA_SIDESTEP, 0, Integer.class);
        this.entityData.define(DATA_DISPLAY_ITEM_2, null, ItemStack.class);
        this.entityData.define(DATA_FACING_2, 0, Integer.class);
        this.entityData.define(DATA_PULLER_ID, -1, Integer.class);
    }

    private void syncDataToClient() {
        this.entityData.set(DATA_START_X, this.startBX);
        this.entityData.set(DATA_START_Y, this.startBY);
        this.entityData.set(DATA_START_Z, this.startBZ);
        this.entityData.set(DATA_END_X, this.endBX);
        this.entityData.set(DATA_END_Y, this.endBY);
        this.entityData.set(DATA_END_Z, this.endBZ);
        this.entityData.set(DATA_PROGRESS, (int) Math.round(this.progress * 100000.0));
        this.entityData.set(DATA_SPEED, (int) Math.round(this.speed * 10000.0));
        int flags = (this.state & 0x3)
            | ((this.cargoType & 0x3) << 2)
            | (((this.slotA + 1) & 0x7) << 4)
            | (((this.slotB + 1) & 0x7) << 7)
            | ((this.tension & 0x3) << 10)
            | ((this.reinforced ? 1 : 0) << 12)
            | ((this.doubleCarrier ? 1 : 0) << 13)
            | ((this.cargoType2 & 0x3) << 14)
            | ((this.mergedDoubleChest ? 1 : 0) << 16)
            | ((this.pullAction & 0x3) << 18)
            | ((this.midCableParked ? 1 : 0) << 22)
            | ((this.cargo3D ? 1 : 0) << 23)
            | ((this.cargo3D2 ? 1 : 0) << 24);
        this.entityData.set(DATA_FLAGS, flags);
        this.entityData.set(DATA_FACING, Math.round(this.cargoFacingYaw * 10.0f));
        int d1Id = (this.displayStack != null) ? this.displayStack.itemID : -1;
        int d1Cnt = (this.displayStack != null) ? this.displayStack.stackSize : -1;
        int d1Meta = (this.displayStack != null) ? this.displayStack.getMetadata() : -1;
        if (d1Id != this.lastSyncedDisp1Id || d1Cnt != this.lastSyncedDisp1Count || d1Meta != this.lastSyncedDisp1Meta) {
            this.lastSyncedDisp1Id = d1Id;
            this.lastSyncedDisp1Count = d1Cnt;
            this.lastSyncedDisp1Meta = d1Meta;
            this.entityData.set(DATA_DISPLAY_ITEM, this.displayStack != null ? this.displayStack.copy() : null);
        }
        this.entityData.set(DATA_SIDESTEP, Math.round(this.sidestep * 1000.0f));
        int d2Id = (this.displayStack2 != null) ? this.displayStack2.itemID : -1;
        int d2Cnt = (this.displayStack2 != null) ? this.displayStack2.stackSize : -1;
        int d2Meta = (this.displayStack2 != null) ? this.displayStack2.getMetadata() : -1;
        if (d2Id != this.lastSyncedDisp2Id || d2Cnt != this.lastSyncedDisp2Count || d2Meta != this.lastSyncedDisp2Meta) {
            this.lastSyncedDisp2Id = d2Id;
            this.lastSyncedDisp2Count = d2Cnt;
            this.lastSyncedDisp2Meta = d2Meta;
            this.entityData.set(DATA_DISPLAY_ITEM_2, this.displayStack2 != null ? this.displayStack2.copy() : null);
        }
        this.entityData.set(DATA_FACING_2, Math.round(this.cargoFacingYaw2 * 10.0f));
        this.entityData.set(DATA_PULLER_ID, this.beingPulled ? this.pullerEntityId : -1);
    }

    private void readFromSynchedData() {
        this.startBX = this.entityData.getInt(DATA_START_X);
        this.startBY = this.entityData.getInt(DATA_START_Y);
        this.startBZ = this.entityData.getInt(DATA_START_Z);
        this.endBX = this.entityData.getInt(DATA_END_X);
        this.endBY = this.entityData.getInt(DATA_END_Y);
        this.endBZ = this.entityData.getInt(DATA_END_Z);
        this.progress = Math.max(0.0, Math.min(1.0, this.entityData.getInt(DATA_PROGRESS) / 100000.0));
        this.speed = Math.max(0.0, this.entityData.getInt(DATA_SPEED) / 10000.0);
        int flags = this.entityData.getInt(DATA_FLAGS);
        this.state = flags & 0x3;
        this.cargoType = (flags >> 2) & 0x3;
        this.slotA = ((flags >> 4) & 0x7) - 1;
        this.slotB = ((flags >> 7) & 0x7) - 1;
        this.tension = ZiplineMath.clampTension((flags >> 10) & 0x3);
        this.reinforced = ((flags >> 12) & 0x1) != 0;
        this.doubleCarrier = ((flags >> 13) & 0x1) != 0;
        this.cargoType2 = (flags >> 14) & 0x3;
        this.mergedDoubleChest = ((flags >> 16) & 0x1) != 0;
        this.pullAction = (byte) ((flags >> 18) & 0x3);
        this.midCableParked = ((flags >> 22) & 0x1) != 0;
        this.cargo3D = ((flags >> 23) & 0x1) != 0;
        this.cargo3D2 = ((flags >> 24) & 0x1) != 0;
        this.cargoFacingYaw = this.entityData.getInt(DATA_FACING) / 10.0f;
        this.displayStack = this.entityData.getItemStack(DATA_DISPLAY_ITEM);
        this.sidestep = Math.max(-1.0f, Math.min(1.0f, this.entityData.getInt(DATA_SIDESTEP) / 1000.0f));
        this.displayStack2 = this.entityData.getItemStack(DATA_DISPLAY_ITEM_2);
        this.cargoFacingYaw2 = this.entityData.getInt(DATA_FACING_2) / 10.0f;
        this.pullerEntityId = this.entityData.getInt(DATA_PULLER_ID);
        this.beingPulled = this.pullerEntityId != -1;
    }

    private void recomputeLength() {
        double[] a = ZiplineMath.attachPoint(this.world, startBX, startBY, startBZ, slotA);
        double[] b = ZiplineMath.attachPoint(this.world, endBX, endBY, endBZ, slotB);
        this.totalLength = Math.max(1.0, ZiplineMath.distance(a[0], a[1], a[2], b[0], b[1], b[2]));
    }

    private double[] getCablePoint(double t) {
        double[] a = ZiplineMath.attachPoint(this.world, startBX, startBY, startBZ, slotA);
        double[] b = ZiplineMath.attachPoint(this.world, endBX, endBY, endBZ, slotB);
        return ZiplineMath.getPoint(a[0], a[1], a[2], b[0], b[1], b[2], tension, t);
    }

    private double[] getCableTangent(double t) {
        double[] a = ZiplineMath.attachPoint(this.world, startBX, startBY, startBZ, slotA);
        double[] b = ZiplineMath.attachPoint(this.world, endBX, endBY, endBZ, slotB);
        return ZiplineMath.getTangent(a[0], a[1], a[2], b[0], b[1], b[2], tension, t);
    }

    @Override
    protected boolean makeStepSound() {
        return false;
    }

    @Override
    public boolean canInteract() {
        return !this.removed;
    }

    @Override
    public boolean isPickable() {
        return !this.removed;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void causeFallDamage(float distance) {
    }

    @Override
    public boolean hurt(Entity attacker, int damage, DamageType type) {
        if (this.removed) {
            return false;
        }
        if (this.world.isClientSide) {
            return true;
        }
        if (attacker instanceof Player) {
            if (this.cargoType != CARGO_EMPTY || this.cargoType2 != CARGO_EMPTY) {
                if (this.doubleCarrier) {
                    int hook = pickHookSlot((Player) attacker);
                    int targetType = (hook == 1) ? this.cargoType : this.cargoType2;
                    if (targetType == CARGO_EMPTY) {
                        hook = (hook == 1) ? 2 : 1;
                    }
                    dropOnlySlot(hook, 0.0, 0.05, 0.0);
                    this.mergedDoubleChest = false;
                } else {
                    dropOnlyCargo(0.0, 0.05, 0.0);
                }
                if (!this.midCableParked) {
                    rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                }
                syncDataToClient();
                playDetachEffect(1.05f);
                return true;
            }
            dropPulleyItem(0.0, 0.05, 0.0);
            playDetachEffect(0.9f);
            int ax = startBX, ay = startBY, az = startBZ, bx = endBX, by = endBY, bz = endBZ;
            this.remove();
            rebalanceParkedSlots(this.world, ax, ay, az, bx, by, bz);
            return true;
        }
        return false;
    }

    @Override
    public boolean interact(Player player) {
        if (player == null || this.removed) {
            return false;
        }
        if (!player.isSneaking()) {
            HandPick magnetCheck = ZiplineOffhandHelper.getActiveHandItem(player);
            if (magnetCheck.stack != null && magnetCheck.stack.getItem() == ZiplineMod.ZIPLINE_MAGNET) {
                if (magnetCheck.fromOffhand) {
                    magnetCheck.stack.getItem().onUseItem(magnetCheck.stack, this.world, player);
                }
                return false;
            }
        }
        if (this.world.isClientSide) {
            return true;
        }

        // Catch suspended cargo items even while moving
        if (this.state == STATE_MOVING) {
            if (!player.isSneaking()) {
                int hook = this.doubleCarrier ? pickHookSlot(player) : 1;
                if (hook == 2 && this.cargoType2 == CARGO_ITEM && this.displayStack2 != null) {
                    retrieveSlot(player, 2);
                    ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_caught");
                } else if (hook == 1 && this.cargoType == CARGO_ITEM && this.displayStack != null) {
                    retrieveSlot(player, 1);
                    ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_caught");
                } else if (this.cargoType2 == CARGO_ITEM && this.displayStack2 != null) {
                    retrieveSlot(player, 2);
                    ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_caught");
                } else if (this.cargoType == CARGO_ITEM && this.displayStack != null) {
                    retrieveSlot(player, 1);
                    ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_caught");
                }
            }
            return true;
        }

        refreshLinkMetadata();

        HandPick active = ZiplineOffhandHelper.getActiveHandItem(player);
        ItemStack held = active.stack;
        boolean hasHeld = held != null && held.stackSize > 0;

        if (player.isSneaking() && hasHeld && isFireflyLanternStack(held)) {
            int targetHook = this.doubleCarrier ? pickHookSlot(player) : 1;
            int targetType = (targetHook == 1) ? this.cargoType : this.cargoType2;
            if (targetType == CARGO_EMPTY) {
                ItemStack mounted = held.copy();
                mounted.stackSize = 1;
                if (targetHook == 1) {
                    this.cargoType = CARGO_ITEM;
                    this.displayStack = mounted;
                    this.cargoFacingYaw = getCanonicalYawDeg();
                    this.cargo3D = true;
                } else {
                    this.cargoType2 = CARGO_ITEM;
                    this.displayStack2 = mounted;
                    this.cargoFacingYaw2 = getCanonicalYawDeg();
                    this.cargo3D2 = true;
                }
                this.syncDataToClient();
                if (!this.midCableParked) {
                    rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                }
                consumeHeldAmount(player, active, held, 1);
                playAttachEffect(this, 1.15f);
                ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_lantern_3d");
                return true;
            }
        }

        if (player.isSneaking() && this.doubleCarrier && hasHeld && isChestStack(held)) {
            int hook = pickHookSlot(player);
            int clickedType = (hook == 1) ? this.cargoType : this.cargoType2;
            int otherHook = (hook == 1) ? 2 : 1;
            int otherType = (otherHook == 1) ? this.cargoType : this.cargoType2;
            if (clickedType == CARGO_EMPTY && otherType == CARGO_CHEST) {
                attachChestToDoubleHook(player, active, held, hook, otherHook, otherType, true);
                return true;
            }
        }

        if (player.isSneaking()) {
            if (this.tickCount - this.dispatchArmTick <= 15) {
                launchAlongCable();
                ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_launched");
            } else {
                this.dispatchArmTick = this.tickCount;
                float vol = ZiplineConfig.getEffectiveVolume(0.45f);
                if (vol > 0.001f) {
                    this.world.playSoundEffect(
                        null, SoundCategory.ENTITY_SOUNDS,
                        this.x, this.y, this.z,
                        "bta_zipline:zipline.attach", vol, 1.4f
                    );
                }
                if (ZiplineConfig.particlesEnabled) {
                    this.world.spawnParticle("smoke", this.x, this.y + 0.06, this.z, 0.0, 0.03, 0.0, 0);
                }
                ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_arm");
            }
            return true;
        }

        if (isMergedDoubleChest()) {
            player.displayChestScreen(
                new ContainerCompound("container.bta_zipline.cargo_double_chest.name", this, new Hook2ChestContainer()) {
                    @Override
                    public boolean stillValid(Player p) {
                        return super.stillValid(p) && isMergedDoubleChest();
                    }
                },
                this.x, this.y, this.z
            );
            return true;
        }

        if (this.doubleCarrier) {
            int hook = pickHookSlot(player);
            int clickedType = (hook == 1) ? this.cargoType : this.cargoType2;
            int otherHook = (hook == 1) ? 2 : 1;
            int otherType = (otherHook == 1) ? this.cargoType : this.cargoType2;

            if (clickedType == CARGO_CHEST) {
                if (hook == 1) {
                    player.displayChestScreen(this, this.x, this.y, this.z);
                } else {
                    player.displayChestScreen(new Hook2ChestContainer(), this.x, this.y, this.z);
                }
                return true;
            }

            if (hasHeld && tryMergeSlabSlot(player, active, hook)) {
                return true;
            }

            if (!hasHeld) {
                if (clickedType == CARGO_ITEM) {
                    retrieveSlot(player, hook);
                    return true;
                }
                if (clickedType == CARGO_EMPTY) {
                    ItemStack otherDisp = (otherHook == 1) ? this.displayStack : this.displayStack2;
                    ItemStack[] otherChest = (otherHook == 1) ? this.chestItems : this.chestItems2;
                    boolean other3D = (otherHook == 1) ? this.cargo3D : this.cargo3D2;
                    boolean carriedOnRear = (otherHook == 2);
                    boolean riderOnRear = (hook == 2);
                    double hookSignCanonical = (hook == 1) ? 1.0 : -1.0;
                    double hookSignAlongTravel = isCanonicalOrder() ? hookSignCanonical : -hookSignCanonical;
                    double len = Math.max(2.0, this.totalLength);
                    double hookProgress = Math.max(0.015, Math.min(0.985, this.progress + hookSignAlongTravel * 0.34 / len));
                    boolean started = ZiplineRideHelper.startRide(
                        this.world, player,
                        startBX, startBY, startBZ,
                        endBX, endBY, endBZ,
                        slotA, slotB, tension,
                        hookProgress, true,
                        this.reinforced, true, true, this.pulleyDamage,
                        null, false, -1,
                        otherType, otherDisp, otherChest, carriedOnRear, riderOnRear, other3D
                    );
                    if (started) {
                        int ax = startBX, ay = startBY, az = startBZ, bx = endBX, by = endBY, bz = endBZ;
                        this.remove();
                        rebalanceParkedSlots(this.world, ax, ay, az, bx, by, bz);
                    }
                    return true;
                }
                return true;
            }

            if (clickedType != CARGO_EMPTY) {
                return true;
            }

            if (isDisallowedCargo(held)) {
                ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_layer_disallowed");
                return true;
            }

            if (isChestStack(held)) {
                attachChestToDoubleHook(player, active, held, hook, otherHook, otherType, false);
                return true;
            }

            int take = computeMountCount(held);
            ItemStack mounted = held.copy();
            mounted.stackSize = take;
            if (mounted.getItem() == ZiplineMod.ZIPLINE_MAGNET) {
                mounted.setMetadata(0);
            }
            float mountYaw = isRotatable3DBlock(mounted) ? snapPlayerFacingYaw(player) : getCanonicalYawDeg();
            if (hook == 1) {
                this.cargoType = CARGO_ITEM;
                this.displayStack = mounted;
                this.cargoFacingYaw = mountYaw;
                this.cargo3D = false;
            } else {
                this.cargoType2 = CARGO_ITEM;
                this.displayStack2 = mounted;
                this.cargoFacingYaw2 = mountYaw;
                this.cargo3D2 = false;
            }
            this.syncDataToClient();
            if (!this.midCableParked) {
                rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
            }
            consumeHeldAmount(player, active, held, take);
            playAttachEffect(this, 1.15f);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_item_attached");
            return true;
        }

        // Single Pulley path
        if (this.cargoType == CARGO_CHEST) {
            player.displayChestScreen(this, this.x, this.y, this.z);
            return true;
        }

        if (hasHeld && tryMergeSlabSlot(player, active, 1)) {
            return true;
        }

        if (this.cargoType == CARGO_ITEM) {
            retrieveSlot(player, 1);
            return true;
        }

        if (!hasHeld) {
            boolean started = ZiplineRideHelper.startRide(
                this.world, player,
                startBX, startBY, startBZ,
                endBX, endBY, endBZ,
                slotA, slotB, tension,
                this.progress, true,
                this.reinforced, false, true, this.pulleyDamage
            );
            if (started) {
                int ax = startBX, ay = startBY, az = startBZ, bx = endBX, by = endBY, bz = endBZ;
                this.remove();
                rebalanceParkedSlots(this.world, ax, ay, az, bx, by, bz);
            }
            return true;
        }

        if (isDisallowedCargo(held)) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_layer_disallowed");
            return true;
        }

        if (isChestStack(held)) {
            ItemStack oneChest = held.copy();
            oneChest.stackSize = 1;
            java.util.Arrays.fill(this.chestItems, null);
            this.cargoType = CARGO_CHEST;
            this.displayStack = oneChest;
            this.cargoFacingYaw = computePlayerSideChestYaw(player, this);
            this.cargo3D = false;
            this.syncDataToClient();
            if (!this.midCableParked) {
                rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
            }
            consumeHeldAmount(player, active, held, 1);
            playAttachEffect(this, 0.95f);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_chest_attached");
            return true;
        }

        int take = computeMountCount(held);
        ItemStack mounted = held.copy();
        mounted.stackSize = take;
        if (mounted.getItem() == ZiplineMod.ZIPLINE_MAGNET) {
            mounted.setMetadata(0);
        }
        this.cargoType = CARGO_ITEM;
        this.displayStack = mounted;
        this.cargoFacingYaw = isRotatable3DBlock(mounted) ? snapPlayerFacingYaw(player) : getCanonicalYawDeg();
        this.cargo3D = false;
        this.syncDataToClient();
        if (!this.midCableParked) {
            rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        }
        consumeHeldAmount(player, active, held, take);
        playAttachEffect(this, 1.15f);
        ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_item_attached");
        return true;
    }

    private void attachChestToDoubleHook(Player player, HandPick active, ItemStack held,
                                         int hook, int otherHook, int otherType, boolean keepSeparate) {
        ItemStack oneChest = held.copy();
        oneChest.stackSize = 1;
        ItemStack otherDisplay = (otherHook == 1) ? this.displayStack : this.displayStack2;
        boolean merging = (!keepSeparate && otherType == CARGO_CHEST
            && otherDisplay != null
            && otherDisplay.itemID == held.itemID
            && otherDisplay.getMetadata() == held.getMetadata());
        float chestFacing = merging
            ? (otherHook == 1 ? this.cargoFacingYaw : this.cargoFacingYaw2)
            : computePlayerSideChestYaw(player, this);
        if (hook == 1) {
            java.util.Arrays.fill(this.chestItems, null);
            this.cargoType = CARGO_CHEST;
            this.displayStack = oneChest;
            this.cargoFacingYaw = chestFacing;
            this.cargo3D = false;
        } else {
            java.util.Arrays.fill(this.chestItems2, null);
            this.cargoType2 = CARGO_CHEST;
            this.displayStack2 = oneChest;
            this.cargoFacingYaw2 = chestFacing;
            this.cargo3D2 = false;
        }
        if (otherType == CARGO_CHEST) {
            this.mergedDoubleChest = merging;
            if (merging) {
                this.cargoFacingYaw = chestFacing;
                this.cargoFacingYaw2 = chestFacing;
            }
        }
        this.syncDataToClient();
        if (!this.midCableParked) {
            rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        }
        consumeHeldAmount(player, active, held, 1);
        playAttachEffect(this, 0.95f);
        ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_chest_attached");
    }

    private void launchAlongCable() {
        this.dispatchArmTick = -100;
        this.state = STATE_MOVING;
        this.midCableParked = false;
        this.beingPulled = false;
        this.pullerEntityId = -1;
        this.pullingPlayerName = null;
        this.holdAtLimit = false;
        this.pullAction = PacketZiplinePull.ACTION_STOP;
        this.magnetVel = 0.0;
        this.lockedHoldDir = 0.0;
        this.activeHoldMode = PacketZiplinePull.ACTION_STOP;
        this.launchProgress = this.progress;
        this.targetProgress = -1.0;
        this.targetSidestep = 0.0f;
        this.sidestep = 0.0f;
        this.prevSidestep = 0.0f;
        this.lockedSidestepSign = 0.0f;
        this.speed = this.reinforced ? 0.09 : 0.06;
        syncDataToClient();
        rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);

        float vol = ZiplineConfig.getEffectiveVolume(0.75f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.attach", vol, 1.25f
            );
        }
    }

    private static boolean isChestStack(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock<?>)) {
            return false;
        }
        Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
        return block != null && block.getLogic() instanceof BlockLogicChest;
    }

    private static void consumeHeldAmount(Player player, HandPick active, ItemStack held, int count) {
        if (!player.gamemode.consumeBlocks() || held == null || count <= 0) {
            return;
        }
        held.stackSize -= count;
        if (held.stackSize <= 0) {
            int slot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;
            ZiplineOffhandHelper.clearHandSlot(player, active.fromOffhand, slot);
        }
    }

    private int pickHookSlot(Player player) {
        if (!this.doubleCarrier || player == null) {
            return 1;
        }
        double[] tan = getCanonicalTangent();
        double horiz = Math.hypot(tan[0], tan[2]);
        if (horiz < 1.0e-5) {
            return 1;
        }
        double tx = tan[0] / horiz;
        double tz = tan[2] / horiz;

        double eyeX = player.x;
        double eyeY = player.y + player.getHeadHeight();
        double eyeZ = player.z;
        Vec3 look = player.getLookAngle();
        double cx = this.x;
        double cy = this.y - 0.35;
        double cz = this.z;
        double tRay = Math.max(0.0, (cx - eyeX) * look.x + (cy - eyeY) * look.y + (cz - eyeZ) * look.z);
        double hitX = eyeX + look.x * tRay;
        double hitZ = eyeZ + look.z * tRay;
        double proj = (hitX - this.x) * tx + (hitZ - this.z) * tz;
        return proj >= 0.0 ? 1 : 2;
    }

    private boolean tryMergeSlabSlot(Player player, HandPick active, int slotIdx) {
        int type = (slotIdx == 1) ? this.cargoType : this.cargoType2;
        ItemStack disp = (slotIdx == 1) ? this.displayStack : this.displayStack2;
        if (type != CARGO_ITEM || disp == null || disp.stackSize != 1 || !isSlabStack(disp)) {
            return false;
        }
        ItemStack held = active.stack;
        if (held != null && held.stackSize > 0
                && held.itemID == disp.itemID
                && held.getMetadata() == disp.getMetadata()) {
            disp.stackSize = 2;
            this.syncDataToClient();
            if (player.gamemode.consumeBlocks()) {
                held.stackSize -= 1;
                if (held.stackSize <= 0) {
                    int invSlot = player.inventory != null ? player.inventory.getCurrentItemIndex() : -1;
                    ZiplineOffhandHelper.clearHandSlot(player, active.fromOffhand, invSlot);
                }
            }
            playAttachEffect(this, 1.05f);
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_slab_doubled");
            return true;
        }
        return false;
    }

    private void retrieveSlot(Player player, int slotIdx) {
        ItemStack returned;
        if (slotIdx == 1) {
            returned = this.displayStack != null ? this.displayStack.copy() : null;
            this.cargoType = CARGO_EMPTY;
            this.displayStack = null;
            this.cargo3D = false;
        } else {
            returned = this.displayStack2 != null ? this.displayStack2.copy() : null;
            this.cargoType2 = CARGO_EMPTY;
            this.displayStack2 = null;
            this.cargo3D2 = false;
        }
        syncDataToClient();
        rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        giveStackToPlayer(player, returned);
        playDetachEffect(1.1f);
    }

    private static int computeMountCount(ItemStack held) {
        int maxCap = ZiplineConfig.allowStackedCargo ? ZiplineConfig.maxCargoItemStack : 1;
        int take = Math.max(1, Math.min(held.stackSize, maxCap));
        if (isSlabStack(held) && take >= 2 && (take % 2 != 0)) {
            take--;
        }
        return take;
    }

    private static boolean isDisallowedCargo(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        if (stack.getItem() instanceof ItemBlock<?>) {
            Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
            if (block == null) {
                return false;
            }
            return block.getLogic() instanceof BlockLogicLayerBase;
        }
        Item item = stack.getItem();
        return item == Items.STRING
            || item == Items.FEATHER_CHICKEN
            || item == Items.SULPHUR
            || item == Items.SEEDS_WHEAT
            || item == Items.SEEDS_PUMPKIN;
    }

    private static boolean isRotatable3DBlock(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock<?>)) {
            return false;
        }
        Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
        if (block == null) {
            return false;
        }
        BlockLogic logic = block.getLogic();
        return !(logic instanceof BlockLogicChest
            || logic instanceof BlockLogicFence
            || logic instanceof BlockLogicFenceThin
            || logic instanceof BlockLogicFenceGate
            || logic instanceof BlockLogicLadder
            || logic instanceof BlockLogicRail
            || logic instanceof BlockLogicTorch
            || logic instanceof BlockLogicFlower
            || logic instanceof BlockLogicSaplingBase
            || logic instanceof BlockLogicTallGrass
            || logic instanceof BlockLogicButton
            || logic instanceof BlockLogicLever
            || logic instanceof BlockLogicSign
            || logic instanceof BlockLogicRedstone
            || logic instanceof BlockLogicDoor
            || logic instanceof BlockLogicPressurePlate
            || logic instanceof BlockLogicCobweb);
    }

    private static float snapPlayerFacingYaw(Player player) {
        if (player == null) {
            return 0.0f;
        }
        return Math.round(player.yRot / 90.0f) * 90.0f;
    }

    private static boolean isSlabStack(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock<?>)) {
            return false;
        }
        Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
        return block != null && block.getLogic() instanceof BlockLogicSlab;
    }

    private void giveStackToPlayer(Player player, ItemStack stack) {
        if (stack == null || stack.stackSize <= 0) {
            return;
        }
        if (!ZiplineOffhandHelper.giveToInventoryOrOffhand(player, stack) && stack.stackSize > 0) {
            this.dropItem(stack, 0.1f);
        }
    }

    private static float computePlayerSideChestYaw(Player player, EntityZiplineCargo target) {
        double[] tan = target.getCanonicalTangent();
        double dx = player.x - target.x;
        double dz = player.z - target.z;
        double cross = dx * tan[2] - dz * tan[0];
        return computeChestPerpYaw(target.getCanonicalYawDeg(), cross >= 0.0);
    }

    private static float computeChestPerpYaw(float cableYaw, boolean positiveSide) {
        return cableYaw + (positiveSide ? 90.0f : -90.0f);
    }

    private void playAttachEffect(EntityZiplineCargo target, float pitch) {
        float vol = ZiplineConfig.getEffectiveVolume(0.7f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                target.x, target.y, target.z,
                "bta_zipline:zipline.attach", vol, pitch
            );
        }
    }

    private void playDetachEffect(float pitch) {
        float vol = ZiplineConfig.getEffectiveVolume(0.65f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.detach", vol, pitch
            );
        }
    }

    private boolean refreshLinkMetadata() {
        if (this.world == null || !this.world.isBlockLoaded(startBX, startBY, startBZ)) {
            return false;
        }
        TileEntity te = this.world.getTileEntity(startBX, startBY, startBZ);
        if (te instanceof TileEntityZiplineAnchor) {
            TileEntityZiplineAnchor anchor = (TileEntityZiplineAnchor) te;
            AnchorLink link = anchor.getLink(endBX, endBY, endBZ);
            if (link != null) {
                int newSlotA = anchor.getEffectiveSlot(link);
                int newSlotB = anchor.getPartnerSlot(endBX, endBY, endBZ, startBX, startBY, startBZ);
                boolean changed = (this.tension != link.tension || this.slotA != newSlotA || this.slotB != newSlotB);
                this.tension = link.tension;
                this.slotA = newSlotA;
                this.slotB = newSlotB;
                recomputeLength();
                return changed;
            }
        }
        return false;
    }

    private double computeCargoWeight() {
        double w = 0.0;
        if (this.cargoType == CARGO_ITEM) {
            int count = this.displayStack != null ? Math.max(1, this.displayStack.stackSize) : 1;
            w += 0.15 + 0.25 * (Math.min(64, count) / 64.0);
        } else if (this.cargoType == CARGO_CHEST) {
            int filledSlots = 0;
            for (ItemStack s : this.chestItems) {
                if (s != null && s.stackSize > 0) {
                    filledSlots++;
                }
            }
            w += 0.28 + 0.72 * (filledSlots / 27.0);
        }
        if (this.cargoType2 == CARGO_ITEM) {
            int count2 = this.displayStack2 != null ? Math.max(1, this.displayStack2.stackSize) : 1;
            w += 0.12 + 0.20 * (Math.min(64, count2) / 64.0);
        } else if (this.cargoType2 == CARGO_CHEST) {
            int filledSlots2 = 0;
            for (ItemStack s : this.chestItems2) {
                if (s != null && s.stackSize > 0) {
                    filledSlots2++;
                }
            }
            w += 0.28 + 0.72 * (filledSlots2 / 27.0);
        }
        return w;
    }

    private void updateParkedSidestep() {
        if (!ZiplineConfig.trolleySidestep) {
            this.targetSidestep = 0.0f;
        } else {
            AABB box = AABB.getTemporaryBB(
                this.x - 4.0, this.y - 4.0, this.z - 4.0,
                this.x + 4.0, this.y + 4.0, this.z + 4.0
            );
            boolean passing = false;
            for (EntityZiplineTrolley t : this.world.getEntitiesWithinAABB(EntityZiplineTrolley.class, box)) {
                if (t == null || t.removed) continue;
                if (!t.isStopped() && t.getCurrentSpeed() > 0.03 && t.matchesCable(startBX, startBY, startBZ, endBX, endBY, endBZ)) {
                    double theirT = t.progressAlong(startBX, startBY, startBZ);
                    if (Math.abs(theirT - this.progress) * this.totalLength < 2.8) {
                        passing = true;
                        break;
                    }
                }
            }
            if (!passing) {
                double myHalf = halfWidthFor(this);
                for (EntityZiplineCargo other : this.world.getEntitiesWithinAABB(EntityZiplineCargo.class, box)) {
                    if (other == null || other == this || other.removed) continue;
                    if (other.beingPulled) {
                        if (ZiplineConfig.pullPassingMode == 0 && other.matchesCable(startBX, startBY, startBZ, endBX, endBY, endBZ)) {
                            // A magnet-pulled pulley passes through us: swing aside while it slides TOWARD us and while
                            // it really overlaps us (it may stop inside our slot while the key is held). Queue
                            // neighbours at the normal spacing do not count, and a held pulley moving away from us (or
                            // standing still next to us) never makes us twitch.
                            double otherT = other.progressAlong(startBX, startBY, startBZ);
                            double gapBlocks = Math.abs(otherT - this.progress) * this.totalLength;
                            boolean overlapping = gapBlocks < myHalf + halfWidthFor(other) - 0.02;
                            boolean sameStart = other.startBX == this.startBX && other.startBY == this.startBY
                                && other.startBZ == this.startBZ;
                            double holdDirHere = sameStart ? other.lockedHoldDir : -other.lockedHoldDir;
                            boolean approaching = other.speed > 0.018 && holdDirHere != 0.0 && gapBlocks < 2.6
                                && Math.signum(this.progress - otherT) == Math.signum(holdDirHere);
                            if (overlapping || approaching) {
                                passing = true;
                                break;
                            }
                        }
                        continue;
                    }
                    if (other.state == STATE_PARKED) {
                        // Queue re-flow (magnet swap, release, compaction) makes two parked pulleys cross: both swing aside
                        if (this.state == STATE_PARKED && !this.beingPulled
                                && (other.targetProgress >= 0.0 || this.targetProgress >= 0.0)
                                && other.matchesCable(startBX, startBY, startBZ, endBX, endBY, endBZ)) {
                            double otherT = other.progressAlong(startBX, startBY, startBZ);
                            double gapBlocks = Math.abs(otherT - this.progress) * this.totalLength;
                            if (gapBlocks < myHalf + halfWidthFor(other) - 0.02) {
                                passing = true;
                                break;
                            }
                        }
                        continue;
                    }
                    if (other.state != STATE_MOVING) continue;
                    if (other.startBX == this.startBX && other.startBY == this.startBY && other.startBZ == this.startBZ
                            && other.endBX == this.endBX && other.endBY == this.endBY && other.endBZ == this.endBZ
                            && other.launchProgress < this.progress - 0.002) {
                        double deltaBlocks = (other.progress - this.progress) * this.totalLength;
                        if (deltaBlocks > -2.5 && deltaBlocks < 1.8) {
                            passing = true;
                            break;
                        }
                    } else if ((ZiplineConfig.cargoArrivalMode == 1 || this.midCableParked)
                            && other.startBX == this.endBX && other.startBY == this.endBY && other.startBZ == this.endBZ
                            && other.endBX == this.startBX && other.endBY == this.startBY && other.endBZ == this.startBZ) {
                        double otherFromStart = 1.0 - other.progress;
                        double deltaBlocks = Math.abs(otherFromStart - this.progress) * this.totalLength;
                        if (deltaBlocks < 2.6) {
                            passing = true;
                            break;
                        }
                    }
                }
            }

            if (passing) {
                if (this.lockedSidestepSign == 0.0f) {
                    List<EntityZiplineCargo> queue = findParkedCargoAtEnd(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                    int idx = queue.indexOf(this);
                    if (idx < 0) idx = this.id;
                    this.lockedSidestepSign = (idx % 2 == 0) ? 1.0f : -1.0f;
                }
                this.targetSidestep = this.lockedSidestepSign;
            } else {
                this.targetSidestep = 0.0f;
            }
        }

        if (Math.abs(this.targetSidestep - this.sidestep) > 0.005f) {
            float rate = this.targetSidestep != 0.0f ? 0.22f : 0.12f;
            if (Math.abs(this.targetSidestep - this.sidestep) <= rate) {
                this.sidestep = this.targetSidestep;
            } else {
                this.sidestep += Math.signum(this.targetSidestep - this.sidestep) * rate;
            }
            if (Math.abs(this.sidestep) < 0.01f && this.targetSidestep == 0.0f) {
                this.lockedSidestepSign = 0.0f;
            }
            syncDataToClient();
        } else if (Math.abs(this.sidestep) < 0.01f && this.targetSidestep == 0.0f) {
            this.lockedSidestepSign = 0.0f;
        }
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.yRotO = this.yRot;
        this.xRotO = this.xRot;
        this.prevSidestep = this.sidestep;
        this.tickCount++;

        if (this.world.isClientSide) {
            readFromSynchedData();
            recomputeLength();
            if (this.startBX != this.endBX || this.startBY != this.endBY || this.startBZ != this.endBZ) {
                double[] pos = getCablePoint(this.progress);
                this.setPos(pos[0], pos[1], pos[2]);
                if (this.totalLength > 1.0 && this.progress < 0.999) {
                    double[] tan = getCableTangent(this.progress);
                    this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
                }
            }
            if (ZiplineConfig.particlesEnabled) {
                spawnLanternParticles();
            }
            return;
        }

        if (ZiplineConfig.particlesEnabled) {
            spawnLanternParticles();
        }

        if (this.magnetPinTicks > 0) {
            this.magnetPinTicks--;
        }
        if (this.queueResyncTicks > 0 && --this.queueResyncTicks == 0) {
            // First second after a world load: targetProgress is not saved, so re-flow the queue once both anchors exist
            if (this.state == STATE_PARKED && !this.beingPulled
                    && this.world.isBlockLoaded(startBX, startBY, startBZ)
                    && this.world.isBlockLoaded(endBX, endBY, endBZ)) {
                if (this.resyncWasHeld && this.midCableParked) {
                    // the world was saved while a magnet held this pulley: inside a queue it takes its place there
                    recomputeLength();
                    int joinQueue = findReleaseQueue(Math.max(2.0, this.totalLength));
                    if (joinQueue != 0) {
                        this.midCableParked = false;
                        if (joinQueue == 2) {
                            flipAnchorOrientation();
                        }
                        syncDataToClient();
                        rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
                    }
                }
                this.resyncWasHeld = false;
                if (!this.midCableParked) {
                    rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                } else {
                    separateOverlappingParked(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                }
            } else if (this.state == STATE_PARKED && !this.beingPulled) {
                // an anchor's chunk is not loaded yet (long cable): try again in a second
                this.queueResyncTicks = 20;
            }
        }

        if (this.beingPulled && (this.tickCount - this.pullHeartbeatTick > 4)) {
            stopPullBy(null);
        }

        this.anchorCheckCooldown--;
        if (this.anchorCheckCooldown <= 0) {
            this.anchorCheckCooldown = 5;
            if (!anchorsAndLinkValid()) {
                dropAllContents(0.0, 0.05, 0.0);
                this.remove();
                return;
            }
            boolean metaChanged = refreshLinkMetadata();
            double[] p = getCablePoint(this.progress);
            double posDelta = Math.abs(p[0] - this.x) + Math.abs(p[1] - this.y) + Math.abs(p[2] - this.z);
            if (metaChanged || posDelta > 1.0e-3) {
                this.setPos(p[0], p[1], p[2]);
                double[] tan = getCableTangent(this.progress);
                this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
                syncDataToClient();
            }
        }

        if (this.beingPulled) {
            updateParkedSidestep();
            return;
        }

        if (this.state != STATE_MOVING) {
            if (this.soundCooldown > 0) {
                this.soundCooldown--;
            }
            if (this.targetProgress >= 0.0) {
                recomputeLength();
                double diff = this.targetProgress - this.progress;
                double step = 0.14 / Math.max(2.0, this.totalLength);
                double remainingBlocks = Math.abs(diff) * this.totalLength;
                if (Math.abs(diff) <= step) {
                    this.progress = this.targetProgress;
                    this.targetProgress = -1.0;
                } else {
                    this.progress += Math.signum(diff) * step;
                }
                // Rolling to another place in the queue (magnet swap, queue closing up, release) sounds like rolling
                if (remainingBlocks > 0.25 && this.soundCooldown <= 0) {
                    playQueueRollSound();
                    this.soundCooldown = 8;
                }
                double[] p = getCablePoint(this.progress);
                this.setPos(p[0], p[1], p[2]);
                double[] tan = getCableTangent(this.progress);
                this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
                syncDataToClient();
            } else if (this.tickCount % 10 == 0 && this.totalLength > 1.5) {
                AABB nearBox = AABB.getTemporaryBB(
                    this.x - 2.5, this.y - 2.5, this.z - 2.5,
                    this.x + 2.5, this.y + 2.5, this.z + 2.5
                );
                double myEffT = (this.targetProgress >= 0.0) ? this.targetProgress : this.progress;
                boolean needsSep = false;
                for (EntityZiplineCargo other : this.world.getEntitiesWithinAABB(EntityZiplineCargo.class, nearBox)) {
                    if (other != null && other != this && !other.removed && other.state == STATE_PARKED
                            && !other.beingPulled && other.matchesCable(startBX, startBY, startBZ, endBX, endBY, endBZ)) {
                        double otherEffRaw = (other.targetProgress >= 0.0) ? other.targetProgress : other.progress;
                        double otherEffT = (other.startBX == this.startBX && other.startBY == this.startBY && other.startBZ == this.startBZ)
                            ? otherEffRaw
                            : (1.0 - otherEffRaw);
                        if (Math.abs(otherEffT - myEffT) * this.totalLength < halfWidthFor(this) + halfWidthFor(other) + 0.02) {
                            needsSep = true;
                            break;
                        }
                    }
                }
                if (!needsSep) {
                    for (EntityZiplineTrolley t : this.world.getEntitiesWithinAABB(EntityZiplineTrolley.class, nearBox)) {
                        if (t != null && !t.removed && t.isStopped() && t.matchesCable(startBX, startBY, startBZ, endBX, endBY, endBZ)) {
                            double rT = t.getCenterProgressAlong(startBX, startBY, startBZ);
                            if (Math.abs(rT - myEffT) * this.totalLength < halfWidthFor(this) + t.getHalfWidth() + 0.02) {
                                needsSep = true;
                                break;
                            }
                        }
                    }
                }
                if (needsSep) {
                    separateOverlappingParked(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                }
            }
            updateParkedSidestep();
            return;
        }

        recomputeLength();
        double[] tan = getCableTangent(this.progress);
        double sinTheta = -tan[1];
        double weight = computeCargoWeight();
        double tensionSpeed = ZiplineMath.getSpeedMultiplier(this.tension) * (this.reinforced ? 1.12 : 1.0);

        double maxCargoSpeed = (0.68 - 0.16 * weight) * tensionSpeed;
        double minClimbSpeed = Math.max(0.11, (0.24 - 0.11 * weight) * tensionSpeed);

        this.speed += sinTheta * (0.024 + 0.018 * weight);
        if (sinTheta >= -0.05) {
            double cruise = Math.max(minClimbSpeed, 0.26 * tensionSpeed);
            if (this.speed < cruise) {
                this.speed = Math.min(cruise, this.speed + 0.020);
            }
        } else {
            if (this.speed < minClimbSpeed) {
                this.speed = Math.min(minClimbSpeed, this.speed + 0.015);
            }
        }
        this.speed *= 0.992;

        // Optional cargo pulley derailment
        if (ZiplineConfig.derailAffectsCargo && ZiplineConfig.derailChance > 0 && !this.reinforced
                && this.progress > 0.15 && this.progress < 0.85) {
            double base = ZiplineConfig.derailChance == 1 ? 0.00045
                : (ZiplineConfig.derailChance == 2 ? 0.0014 : 0.0035);
            double risk = base * (0.65 + this.speed * 0.9 + weight * 0.45);
            if (this.random.nextDouble() < risk) {
                dropAllContents(tan[0] * this.speed * 0.85, tan[1] * this.speed * 0.5 + 0.05, tan[2] * this.speed * 0.85);
                if (ZiplineConfig.particlesEnabled) {
                    this.world.spawnParticle("smoke", this.x, this.y + 0.05, this.z, 0.0, 0.04, 0.0, 0);
                }
                playDetachEffect(0.65f);
                this.remove();
                return;
            }
        }

        double arriveClearance = Math.min(computeArriveClearance(), Math.max(0.5, this.totalLength - 1.2));
        double distRemaining = (1.0 - this.progress) * this.totalLength;
        if (distRemaining < arriveClearance + 2.4) {
            this.speed = Math.max(0.08, Math.min(this.speed, 0.18 + Math.max(0.0, distRemaining - arriveClearance) * 0.12));
        }

        if (this.speed < 0.06) {
            this.speed = 0.06;
        } else if (this.speed > maxCargoSpeed) {
            this.speed = maxCargoSpeed;
        }

        double arriveProgress = computeArriveProgress();
        double nextProgress = this.progress + (this.speed / Math.max(1.0, this.totalLength));

        if (nextProgress >= arriveProgress) {
            this.progress = Math.max(this.progress, arriveProgress);
            parkAtDestination();
            return;
        }

        this.progress = nextProgress;
        double[] nextPos = getCablePoint(this.progress);
        this.setPos(nextPos[0], nextPos[1], nextPos[2]);

        double[] nextTan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(nextTan[2], nextTan[0]) * 180.0 / Math.PI) - 90.0f;

        syncDataToClient();

        if (this.soundCooldown <= 0) {
            float vol = ZiplineConfig.getEffectiveVolume(0.22f + 0.20f * (float) Math.min(1.0, this.speed / 0.6));
            if (vol > 0.001f) {
                float pitch = (float) Math.max(0.65, Math.min(1.25, 0.88 - 0.16 * weight + this.speed * 0.35));
                this.world.playSoundEffect(
                    null, SoundCategory.ENTITY_SOUNDS,
                    this.x, this.y, this.z,
                    "bta_zipline:zipline.ride", vol, pitch
                );
            }
            this.soundCooldown = 6;
        } else {
            this.soundCooldown--;
        }

        if (ZiplineConfig.particlesEnabled && weight > 0.45 && this.speed > 0.40 && (this.tickCount % 3 == 0)) {
            this.world.spawnParticle("smoke", this.x, this.y + 0.05, this.z, 0.0, 0.02, 0.0, 0);
        }
    }

    private void spawnLanternParticles() {
        double[] cTan = getCanonicalTangent();
        double horiz = Math.hypot(cTan[0], cTan[2]);
        double hxDir = horiz > 1.0e-5 ? cTan[0] / horiz : 0.0;
        double hzDir = horiz > 1.0e-5 ? cTan[2] / horiz : 1.0;
        double pitchRad = Math.toRadians(getCanonicalPitchDeg());
        double zSpan = this.doubleCarrier ? (0.34 * Math.cos(pitchRad)) : 0.0;
        double doubleCargoShiftY = this.doubleCarrier
            ? (Math.min(-0.25, -0.34 * Math.abs(Math.sin(pitchRad)) - 0.10) - 0.06 + 0.31)
            : 0.0;

        if (this.cargoType == CARGO_ITEM && this.cargo3D && this.random.nextInt(7) == 0) {
            String particle = getFireflyParticleName(this.displayStack);
            if (particle != null) {
                double hx = this.x + hxDir * zSpan + (this.random.nextDouble() - 0.5) * 0.42;
                double hy = this.y + doubleCargoShiftY - 0.66 + (this.random.nextDouble() - 0.5) * 0.34;
                double hz = this.z + hzDir * zSpan + (this.random.nextDouble() - 0.5) * 0.42;
                this.world.spawnParticle(particle, hx, hy, hz, 0.0, 0.0, 0.0, 0);
            }
        }
        if (this.doubleCarrier && this.cargoType2 == CARGO_ITEM && this.cargo3D2 && this.random.nextInt(7) == 0) {
            String particle2 = getFireflyParticleName(this.displayStack2);
            if (particle2 != null) {
                double hx = this.x - hxDir * zSpan + (this.random.nextDouble() - 0.5) * 0.42;
                double hy = this.y + doubleCargoShiftY - 0.66 + (this.random.nextDouble() - 0.5) * 0.34;
                double hz = this.z - hzDir * zSpan + (this.random.nextDouble() - 0.5) * 0.42;
                this.world.spawnParticle(particle2, hx, hy, hz, 0.0, 0.0, 0.0, 0);
            }
        }
    }

    private double computeArriveClearance() {
        if (ZiplineConfig.cargoArrivalMode == 1) {
            return (this.doubleCarrier || this.cargoType != CARGO_EMPTY) ? (this.doubleCarrier ? 1.52 : 1.38) : 1.10;
        }
        return getDestinationTailDistance(
            this.world, endBX, endBY, endBZ, startBX, startBY, startBZ,
            this.totalLength, halfWidthFor(this)
        );
    }

    private double computeArriveProgress() {
        double arriveClearance = Math.min(computeArriveClearance(), Math.max(0.5, this.totalLength - 1.2));
        return Math.max(0.06, 1.0 - arriveClearance / Math.max(2.0, this.totalLength));
    }

    private boolean anchorsAndLinkValid() {
        if (this.world.isBlockLoaded(startBX, startBY, startBZ)) {
            if (this.world.getBlockId(startBX, startBY, startBZ) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
                return false;
            }
            TileEntity te = this.world.getTileEntity(startBX, startBY, startBZ);
            if (te instanceof TileEntityZiplineAnchor && !((TileEntityZiplineAnchor) te).hasLink(endBX, endBY, endBZ)) {
                return false;
            }
        }
        if (this.world.isBlockLoaded(endBX, endBY, endBZ)) {
            if (this.world.getBlockId(endBX, endBY, endBZ) != ZiplineMod.ZIPLINE_ANCHOR.id()) {
                return false;
            }
            TileEntity teEnd = this.world.getTileEntity(endBX, endBY, endBZ);
            if (teEnd instanceof TileEntityZiplineAnchor && !((TileEntityZiplineAnchor) teEnd).hasLink(startBX, startBY, startBZ)) {
                return false;
            }
        }
        return true;
    }

    private void parkAtDestination() {
        if (!this.reinforced && ZiplineConfig.pulleyDurability) {
            int tripWear = Math.max(1, (int) Math.round(this.totalLength / 18.0));
            this.pulleyDamage += tripWear;
            if (this.pulleyDamage >= 256) {
                dropOnlyCargo(0.0, 0.05, 0.0);
                playDetachEffect(0.6f);
                this.remove();
                return;
            }
        }

        // Flip direction cleanly right where the trolley stopped behind the destination queue!
        int tmpX = startBX, tmpY = startBY, tmpZ = startBZ, tmpSlot = slotA;
        this.startBX = endBX;
        this.startBY = endBY;
        this.startBZ = endBZ;
        this.slotA = slotB;
        this.endBX = tmpX;
        this.endBY = tmpY;
        this.endBZ = tmpZ;
        this.slotB = tmpSlot;

        recomputeLength();
        this.state = STATE_PARKED;
        this.midCableParked = false;
        this.speed = 0.0;
        this.sidestep = 0.0f;
        this.prevSidestep = 0.0f;
        this.targetSidestep = 0.0f;
        this.lockedSidestepSign = 0.0f;
        this.progress = (ZiplineConfig.cargoArrivalMode == 1)
            ? 0.004
            : Math.max(0.02, Math.min(0.96, 1.0 - this.progress));
        this.targetProgress = -1.0;

        double[] pos = getCablePoint(this.progress);
        this.setPos(pos[0], pos[1], pos[2]);
        double[] tan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
        this.yRotO = this.yRot;

        syncDataToClient();
        rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        playDetachEffect(1.0f);
    }

    public static EntityZiplineCargo findAimedCargo(World world, Player player, double maxRange) {
        if (world == null || player == null) {
            return null;
        }
        double eyeX = player.x;
        double eyeY = player.y + player.getHeadHeight();
        double eyeZ = player.z;
        Vec3 look = player.getLookAngle();
        AABB box = AABB.getTemporaryBB(
            eyeX - maxRange, eyeY - maxRange, eyeZ - maxRange,
            eyeX + maxRange, eyeY + maxRange, eyeZ + maxRange
        );
        List<EntityZiplineCargo> list = world.getEntitiesWithinAABB(EntityZiplineCargo.class, box);
        EntityZiplineCargo best = null;
        double bestScore = Double.MAX_VALUE;
        for (EntityZiplineCargo c : list) {
            if (c == null || c.removed) continue;
            double dx = c.x - eyeX;
            double dy = (c.y - 0.30) - eyeY;
            double dz = c.z - eyeZ;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq > maxRange * maxRange || distSq < 0.1) continue;
            double proj = dx * look.x + dy * look.y + dz * look.z;
            if (proj <= 0.25) continue;
            double perpSq = distSq - proj * proj;
            double tol = c.doubleCarrier ? 0.92 : 0.72;
            if (perpSq <= tol * tol) {
                double score = perpSq * 12.0 + Math.sqrt(distSq) * 0.04;
                if (score < bestScore) {
                    bestScore = score;
                    best = c;
                }
            }
        }
        return best;
    }

    /** Distance of the first queue slot from its anchor for this pulley (the same values layoutQueue uses). */
    private double queueFrontDist() {
        return (this.doubleCarrier || this.cargoType != CARGO_EMPTY) ? (this.doubleCarrier ? 1.52 : 1.38) : 1.10;
    }

    /**
     * Where this pulley's first queue place at anchor (ax, ay, az) really is: the nominal first slot, pushed past any
     * rider standing still in front of the queue (the same rule layoutQueue uses).
     */
    private double holdFrontDist(int ax, int ay, int az, int bx, int by, int bz, double len) {
        double myHalf = halfWidthFor(this);
        double d = queueFrontDist();
        List<EntityZiplineTrolley> riders = findStationaryRidersOnCable(this.world, ax, ay, az, bx, by, bz);
        riders.sort(Comparator.comparingDouble(r -> r.getCenterProgressAlong(ax, ay, az)));
        for (EntityZiplineTrolley r : riders) {
            double rDist = r.getCenterProgressAlong(ax, ay, az) * len;
            double rHalf = r.getHalfWidth();
            if (d - myHalf < rDist + rHalf + 0.08 && d + myHalf > rDist - rHalf - 0.08) {
                d = rDist + rHalf + myHalf + 0.08;
            }
        }
        return d;
    }

    /**
     * Magnet limit toward anchor 'start': never closer than its first queue place (holding the first pulley of a queue
     * toward its anchor moves nothing), 0.03 blocks short of it so a pulley pulled up to the front sorts ahead of the
     * pulley that was first until then. Callers also keep the current position inside the limits, so on a cable too
     * short for both queues nothing is ever pulled toward an anchor.
     */
    private double getHoldMinT(double len) {
        return (holdFrontDist(startBX, startBY, startBZ, endBX, endBY, endBZ, len) - 0.03) / Math.max(2.0, len);
    }

    /** Magnet limit toward anchor 'end' (the mirror of getHoldMinT). */
    private double getHoldMaxT(double len) {
        return 1.0 - (holdFrontDist(endBX, endBY, endBZ, startBX, startBY, startBZ, len) - 0.03) / Math.max(2.0, len);
    }

    /**
     * Which anchor queue a pulley the magnet lets go of belongs to: 1 = the queue at 'start', 2 = the queue at 'end',
     * 0 = neither (open cable). Let go inside a queue, or up to half a block beyond the free place right behind its last
     * pulley, it takes that place in the queue (ordered by position) instead of travelling on.
     */
    private int findReleaseQueue(double len) {
        double myHalf = halfWidthFor(this);
        double reachStart = ownQueueReach(startBX, startBY, startBZ, endBX, endBY, endBZ, len, myHalf);
        double reachEnd = ownQueueReach(endBX, endBY, endBZ, startBX, startBY, startBZ, len, myHalf);
        double overStart = this.progress * len - reachStart;
        double overEnd = (1.0 - this.progress) * len - reachEnd;
        if (overStart > 0.5 && overEnd > 0.5) {
            return 0;
        }
        return (overStart <= overEnd) ? 1 : 2;
    }

    /**
     * Distance from anchor (ax, ay, az) of the free place right behind that anchor's own queue (this pulley not
     * counted). Only the queue's members count: riders, mid-cable pulleys and other players' held pulleys behind it do
     * not stretch it. In Push Along the shoved members go back to their places, so the queue is measured closed up.
     */
    private double ownQueueReach(int ax, int ay, int az, int bx, int by, int bz, double len, double myHalf) {
        double reach = myHalf <= 0.36 ? 1.10 : (myHalf > 0.72 ? 1.52 : 1.38);
        List<EntityZiplineCargo> q = findParkedCargoAtEnd(this.world, ax, ay, az, bx, by, bz);
        q.remove(this);
        if (q.isEmpty()) {
            return reach;
        }
        if (ZiplineConfig.pullPassingMode == 1) {
            // first place as the queue will really be laid out (pushed past a rider standing in front of it)
            double d = q.get(0).holdFrontDist(ax, ay, az, bx, by, bz, len);
            for (int i = 1; i < q.size(); i++) {
                d += halfWidthFor(q.get(i - 1)) + halfWidthFor(q.get(i)) + 0.08;
            }
            return Math.max(reach, d + halfWidthFor(q.get(q.size() - 1)) + myHalf + 0.08);
        }
        for (EntityZiplineCargo c : q) {
            reach = Math.max(reach, c.effectiveProgress() * len + halfWidthFor(c) + myHalf + 0.08);
        }
        return reach;
    }

    private double getSnapZoneForEnd(int ax, int ay, int az, int bx, int by, int bz, double len) {
        double tail = getDestinationTailDistance(this.world, ax, ay, az, bx, by, bz, len, halfWidthFor(this));
        return Math.min(len * 0.45, Math.max(4.5, tail + 1.5));
    }

    /**
     * One tap of the magnet key. Attract = one step toward the player, Repel = one step away from the player.
     * - Queued pulley: trades places with its neighbour in that direction (one place in the queue). Once it is the
     *   pulley at the open end of the queue, the next tap sends it along the cable; at the anchor end nothing can
     *   move (a dull click, no jerk).
     * - Mid-cable pulley: travels along the cable in that direction and joins the queue there.
     * - Moving pulley: turns around when it was moving the other way.
     */
    public void applyMagnetStep(Player player, boolean repel) {
        if (this.world.isClientSide || this.removed || player == null) {
            return;
        }
        if (this.beingPulled && this.pullingPlayerName != null && !this.pullingPlayerName.equals(player.username)) {
            playMagnetBlockedEffect(); // another player is holding this pulley with their magnet
            return;
        }
        if (!this.beingPulled && this.magnetPinTicks > 0) {
            playMagnetBlockedEffect(); // another player's magnet is shoving this pulley right now
            return;
        }
        if (this.beingPulled) {
            // a tap never follows a hold on the client; keep the state consistent anyway
            this.state = STATE_PARKED;
            this.midCableParked = true;
        }
        this.lockedHoldDir = 0.0;
        this.activeHoldMode = PacketZiplinePull.ACTION_STOP;
        this.magnetVel = 0.0;
        this.holdAtLimit = false;
        this.beingPulled = false;
        this.pullerEntityId = -1;
        this.pullAction = PacketZiplinePull.ACTION_STOP;
        this.pullingPlayerName = null;

        recomputeLength();
        double len = Math.max(2.0, this.totalLength);
        double[] tan = getCableTangent(this.progress);
        double dx = player.x - this.x;
        double dy = (player.y + player.getHeadHeight() - 0.45) - this.y;
        double dz = player.z - this.z;
        // > 0: the player lies toward 'end' along the cable, < 0: toward 'start'
        double proj = dx * tan[0] + dy * tan[1] + dz * tan[2];

        double dir;
        if (repel) {
            dir = (Math.abs(proj) < 0.35)
                ? (this.progress < 0.5 ? 1.0 : -1.0)
                : ((proj >= 0.0) ? -1.0 : 1.0);
        } else {
            if (Math.abs(proj) < 0.6) {
                // already right at the player
                playMagnetBlockedEffect();
                syncDataToClient();
                return;
            }
            dir = (proj >= 0.0) ? 1.0 : -1.0;
        }

        if (this.state == STATE_MOVING) {
            redirectMovingByMagnet(dir);
            return;
        }

        if (!this.midCableParked) {
            // Queued at anchor 'start': index 0 is next to the anchor, so +1 points toward the open cable
            List<EntityZiplineCargo> queue = findParkedCargoAtEnd(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
            int idx = queue.indexOf(this);
            if (idx >= 0) {
                int neighborIdx = idx + (dir > 0.0 ? 1 : -1);
                if (neighborIdx >= 0 && neighborIdx < queue.size()) {
                    EntityZiplineCargo neighbor = queue.get(neighborIdx);
                    boolean helps = true;
                    if (!repel) {
                        // only trade places when it really brings the pulley closer to the player
                        double playerAlong = this.progress * len + proj;
                        double selfAlong = this.effectiveProgress() * len;
                        double neighborAlong = neighbor.effectiveProgress() * len;
                        helps = Math.abs(playerAlong - neighborAlong) < Math.abs(playerAlong - selfAlong) - 0.05;
                    }
                    if (!helps || neighbor.isMagnetPinned()) {
                        playMagnetBlockedEffect();
                        return;
                    }
                    queue.removeIf(EntityZiplineCargo::isMagnetPinned);
                    int ia = queue.indexOf(this);
                    int ib = queue.indexOf(neighbor);
                    if (ia >= 0 && ib >= 0) {
                        queue.set(ia, neighbor);
                        queue.set(ib, this);
                        layoutQueue(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ, queue, null);
                    }
                    // both pulleys roll to their new places: let each one whirr from the very first tick of the move
                    this.soundCooldown = 0;
                    neighbor.soundCooldown = 0;
                    return;
                }
                if (dir < 0.0) {
                    // front of its queue and the step points into the anchor: nothing can move
                    playMagnetBlockedEffect();
                    return;
                }
                // open end of the queue: the pulley has passed the whole queue, this tap sends it off
            }
        }
        launchByMagnet(dir);
    }

    /** Sends a parked pulley along the cable: dir +1 toward 'end', -1 toward 'start'. */
    private void launchByMagnet(double dir) {
        boolean wasQueued = (this.state == STATE_PARKED && !this.midCableParked);
        int qsx = this.startBX, qsy = this.startBY, qsz = this.startBZ;
        int qex = this.endBX, qey = this.endBY, qez = this.endBZ;
        if (dir < 0.0) {
            flipAnchorOrientation();
        }
        double len = Math.max(2.0, this.totalLength);
        this.midCableParked = false;
        this.targetProgress = -1.0;
        this.magnetPinTicks = 0;
        this.magnetPinOwner = -1;
        this.sidestep = 0.0f;
        this.prevSidestep = 0.0f;
        this.targetSidestep = 0.0f;
        this.lockedSidestepSign = 0.0f;
        double arriveT = computeArriveProgress();
        if (this.progress < arriveT - (0.35 / len)) {
            this.state = STATE_MOVING;
            this.launchProgress = this.progress;
            this.speed = Math.max(0.22, ZiplineConfig.minSpeed * 0.85);
        } else {
            // already at the far queue: join it right here
            flipAnchorOrientation();
            this.state = STATE_PARKED;
            this.speed = 0.0;
        }
        double[] pos = getCablePoint(this.progress);
        this.setPos(pos[0], pos[1], pos[2]);
        double[] nextTan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(nextTan[2], nextTan[0]) * 180.0 / Math.PI) - 90.0f;
        syncDataToClient();
        if (this.state == STATE_PARKED) {
            rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        }
        if (wasQueued) {
            rebalanceParkedSlots(this.world, qsx, qsy, qsz, qex, qey, qez);
        }
        playAttachEffect(this, 1.25f);
    }

    /** A tap on a moving pulley: it turns around when it was moving against the magnet's direction. */
    private void redirectMovingByMagnet(double dir) {
        if (dir > 0.0) {
            // already travelling the way the magnet wants
            playMagnetBlockedEffect();
            return;
        }
        flipAnchorOrientation();
        double len = Math.max(2.0, this.totalLength);
        this.launchProgress = this.progress;
        this.targetProgress = -1.0;
        this.speed = Math.max(0.14, Math.min(this.speed, 0.26));
        if (this.progress >= computeArriveProgress() - (0.35 / len)) {
            parkAtDestination();
            return;
        }
        double[] pos = getCablePoint(this.progress);
        this.setPos(pos[0], pos[1], pos[2]);
        syncDataToClient();
        playAttachEffect(this, 1.25f);
    }

    private void playMagnetBlockedEffect() {
        float vol = ZiplineConfig.getEffectiveVolume(0.35f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.attach", vol, 0.70f
            );
        }
    }

    /** A parked pulley rolling a short way along the cable to its new queue place: a soft, short whirr. */
    private void playQueueRollSound() {
        float vol = ZiplineConfig.getEffectiveVolume(0.20f);
        if (vol > 0.001f) {
            float pitch = 1.05f + (float) ((this.random.nextDouble() - 0.5) * 0.12);
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.ride", vol, pitch
            );
        }
    }

    public void applyMagnetHold(Player player, boolean repel) {
        if (this.world.isClientSide || this.removed || player == null) {
            return;
        }
        if (this.beingPulled && this.pullingPlayerName != null && !this.pullingPlayerName.equals(player.username)) {
            return;
        }
        recomputeLength();
        double len = Math.max(2.0, this.totalLength);

        // Grabbing a queued pulley does NOT re-flow its queue: the neighbours stay where they are (the held pulley
        // is a barrier for every layout until it is released), so nothing slides into the pulley under the magnet.
        this.state = STATE_PARKED;
        this.midCableParked = true;
        this.targetProgress = -1.0;
        this.pullingPlayerName = player.username;
        this.pullAction = repel ? PacketZiplinePull.ACTION_HOLD_REPEL : PacketZiplinePull.ACTION_HOLD_ATTRACT;
        this.pullHeartbeatTick = this.tickCount;
        this.beingPulled = true;
        this.pullerEntityId = player.id;

        double[] tan = getCableTangent(this.progress);
        double dx = player.x - this.x;
        double dy = (player.y + player.getHeadHeight() - 0.45) - this.y;
        double dz = player.z - this.z;
        double proj = dx * tan[0] + dy * tan[1] + dz * tan[2];

        if (this.activeHoldMode != this.pullAction || this.lockedHoldDir == 0.0) {
            double rawDir = (Math.abs(proj) < 0.25 && repel)
                ? (this.progress < 0.5 ? -1.0 : 1.0)
                : ((proj >= 0.0) ? 1.0 : -1.0);
            this.lockedHoldDir = repel ? -rawDir : rawDir;
            this.activeHoldMode = this.pullAction;
        }

        double dir = this.lockedHoldDir;
        if (!repel && ((dir > 0.0 && proj < 0.85) || (dir < 0.0 && proj > -0.85))) {
            this.magnetVel *= 0.35;
            if (this.magnetVel < 0.01) {
                this.magnetVel = 0.0;
            }
            this.speed = 0.0;
            syncDataToClient();
            return;
        }

        double dist = player.distanceTo(this);
        double distNorm = Math.min(1.0, Math.max(0.0, dist / 30.0));
        double targetSpeed = repel
            ? (0.32 - 0.12 * distNorm)
            : (0.12 + 0.30 * Math.pow(Math.max(0.15, 1.0 - distNorm), 1.4));
        if (!repel && Math.abs(proj) < 2.2) {
            targetSpeed = Math.min(targetSpeed, Math.max(0.05, (Math.abs(proj) - 0.75) * 0.28));
        }
        this.magnetVel += (targetSpeed - this.magnetVel) * 0.28;

        // Never past the first queue slot of either anchor: holding the first pulley of a queue toward its own
        // anchor moves nothing (it used to creep 0.18 blocks into the anchor and make its neighbour twitch).
        // (a pulley grabbed while it is still closer to an anchor than that — e.g. mid re-slot — is not yanked out)
        double minT = Math.min(getHoldMinT(len), this.progress);
        double maxT = Math.max(getHoldMaxT(len), this.progress);
        double desiredT = Math.max(minT, Math.min(maxT, this.progress + (dir * this.magnetVel / len)));

        if (ZiplineConfig.pullPassingMode == 1 && Math.abs(desiredT - this.progress) > 1.0e-6) {
            desiredT = resolvePushCollision(desiredT, dir, len, 0, this.id);
        }

        // Pressed against that limit: one dull click when it gets there (as a tap on the first pulley), then silence
        boolean atLimit = (dir < 0.0 && desiredT <= minT + 1.0e-9) || (dir > 0.0 && desiredT >= maxT - 1.0e-9);
        if (atLimit && !this.holdAtLimit) {
            playMagnetBlockedEffect();
        }
        this.holdAtLimit = atLimit;

        double movedBlocks = Math.abs(desiredT - this.progress) * len;
        if (movedBlocks < 0.005) {
            this.magnetVel *= 0.5;
        }
        this.progress = desiredT;
        this.speed = movedBlocks;

        double[] pos = getCablePoint(this.progress);
        this.setPos(pos[0], pos[1], pos[2]);
        double[] nextTan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(nextTan[2], nextTan[0]) * 180.0 / Math.PI) - 90.0f;
        syncDataToClient();

        if (movedBlocks > 0.035) {
            if (this.magnetSoundCooldown <= 0) {
                float vol = ZiplineConfig.getEffectiveVolume(0.18f + 0.14f * (float) Math.min(1.0, movedBlocks / 0.35));
                if (vol > 0.001f) {
                    float pitch = (float) Math.max(0.75, Math.min(1.35, 0.85 + movedBlocks * 0.8));
                    this.world.playSoundEffect(
                        null, SoundCategory.ENTITY_SOUNDS,
                        this.x, this.y, this.z,
                        "bta_zipline:zipline.ride", vol, pitch
                    );
                }
                this.magnetSoundCooldown = 5;
            } else {
                this.magnetSoundCooldown--;
            }
            if (ZiplineConfig.particlesEnabled && (this.tickCount % 4 == 0)) {
                this.world.spawnParticle("smoke", this.x, this.y + 0.05, this.z, 0.0, 0.02, 0.0, 0);
            }
        }
    }

    /** Push Along: shoves the parked pulleys in the way; ownerId = entity id of the held pulley doing the pushing. */
    private double resolvePushCollision(double desiredT, double dir, double len, int depth, int ownerId) {
        // same limits as the hold itself (first queue slot of each anchor; never yanked out when already closer)
        double selfMinT = Math.min(getHoldMinT(len), this.progress);
        double selfMaxT = Math.max(getHoldMaxT(len), this.progress);
        if (depth > 8) {
            return this.progress;
        }
        List<EntityZiplineCargo> all = findAllCargoOnCable(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        final boolean sortAsc = dir > 0.0;
        all.sort((a, b) -> {
            double pa = a.progressAlong(startBX, startBY, startBZ);
            double pb = b.progressAlong(startBX, startBY, startBZ);
            int cmp = sortAsc ? Double.compare(pa, pb) : Double.compare(pb, pa);
            return (cmp != 0) ? cmp : Integer.compare(a.id, b.id);
        });
        for (EntityZiplineCargo other : all) {
            // travelling pulleys are never shoved (they pass through, as everywhere else on the cable)
            if (other == null || other == this || other.removed || other.state == STATE_MOVING) continue;
            double otherT = other.progressAlong(startBX, startBY, startBZ);
            double minGapT = (halfWidthFor(this) + halfWidthFor(other) + 0.08) / len;
            boolean blocking = (dir > 0.0 && otherT >= this.progress - 0.002 && desiredT + minGapT > otherT)
                || (dir < 0.0 && otherT <= this.progress + 0.002 && desiredT - minGapT < otherT);
            if (!blocking) continue;
            if (other.beingPulled) {
                desiredT = (dir > 0.0)
                    ? Math.min(desiredT, otherT - minGapT)
                    : Math.max(desiredT, otherT + minGapT);
                continue;
            }

            double targetOtherT = (dir > 0.0) ? (desiredT + minGapT) : (desiredT - minGapT);
            boolean sameDir = (other.startBX == this.startBX && other.startBY == this.startBY && other.startBZ == this.startBZ);
            boolean otherWasQueued = !other.midCableParked;
            double otherMinT = Math.min(other.getHoldMinT(len), other.progress);
            double otherMaxT = Math.max(other.getHoldMaxT(len), other.progress);
            double actualOtherT;
            if (sameDir) {
                double clampedOtherT = Math.max(otherMinT, Math.min(otherMaxT, targetOtherT));
                double pushed = other.resolvePushCollision(clampedOtherT, dir, len, depth + 1, ownerId);
                other.state = STATE_PARKED;
                other.targetProgress = -1.0;
                other.progress = pushed;
                actualOtherT = pushed;
            } else {
                double revDesired = Math.max(otherMinT, Math.min(otherMaxT, 1.0 - targetOtherT));
                double revPushed = other.resolvePushCollision(revDesired, -dir, len, depth + 1, ownerId);
                other.state = STATE_PARKED;
                other.targetProgress = -1.0;
                other.progress = revPushed;
                actualOtherT = 1.0 - revPushed;
            }
            // "To Queue": a pushed queued pulley stays a member of its queue (the queue re-flows when the magnet is
            // released) instead of being stranded mid-cable. "Stay Here": it stays where it was pushed.
            other.midCableParked = !(otherWasQueued && ZiplineConfig.pulleyReleaseMode == 0);
            // pinned for a moment: queue layouts treat it as a fixed barrier while the push goes on
            other.magnetPinTicks = 8;
            other.magnetPinOwner = ownerId;
            double[] op = other.getCablePoint(other.progress);
            other.setPos(op[0], op[1], op[2]);
            other.syncDataToClient();
            desiredT = (dir > 0.0)
                ? Math.min(desiredT, actualOtherT - minGapT)
                : Math.max(desiredT, actualOtherT + minGapT);
        }
        return Math.max(selfMinT, Math.min(selfMaxT, desiredT));
    }

    public void stopPullBy(Player player) {
        if (!this.beingPulled && this.pullerEntityId == -1) {
            return;
        }
        if (player != null && this.pullingPlayerName != null && !this.pullingPlayerName.equals(player.username)) {
            return;
        }
        double prevHoldDir = this.lockedHoldDir;
        this.beingPulled = false;
        this.pullerEntityId = -1;
        this.pullAction = PacketZiplinePull.ACTION_STOP;
        this.pullingPlayerName = null;
        this.lockedHoldDir = 0.0;
        this.activeHoldMode = PacketZiplinePull.ACTION_STOP;
        this.magnetVel = 0.0;
        this.holdAtLimit = false;
        this.speed = 0.0;

        if (!this.world.isClientSide) {
            recomputeLength();
            double len = Math.max(2.0, this.totalLength);
            // pulleys this magnet pushed may settle again
            clearMagnetPins(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ, this.id);
            // Let go inside a queue (its own or the one at the other anchor): it takes that place in the queue, in
            // both release modes. Only a pulley let go on the open cable travels on ("To Queue") or stays ("Stay Here").
            int joinQueue = findReleaseQueue(len);
            if (joinQueue != 0) {
                this.midCableParked = false;
                if (joinQueue == 2) {
                    flipAnchorOrientation();
                }
                this.state = STATE_PARKED;
                this.speed = 0.0;
                this.targetProgress = -1.0;
                // the final re-flow of both queues below slots it in by position
            } else if (ZiplineConfig.pulleyReleaseMode == 0) {
                this.midCableParked = false;
                if (prevHoldDir != 0.0) {
                    if (prevHoldDir < 0.0) {
                        flipAnchorOrientation();
                    }
                    double distToDest = (1.0 - this.progress) * len;
                    double snapDest = getSnapZoneForEnd(endBX, endBY, endBZ, startBX, startBY, startBZ, len);
                    double arriveT = computeArriveProgress();
                    if (distToDest <= snapDest || this.progress >= arriveT - (0.35 / len)) {
                        flipAnchorOrientation();
                        this.state = STATE_PARKED;
                        this.speed = 0.0;
                        this.targetProgress = -1.0;
                        rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                    } else {
                        this.state = STATE_MOVING;
                        this.launchProgress = this.progress;
                        this.targetProgress = -1.0;
                        this.speed = Math.max(0.20, this.reinforced ? 0.26 : 0.20);
                        this.sidestep = 0.0f;
                        this.prevSidestep = 0.0f;
                        this.targetSidestep = 0.0f;
                        this.lockedSidestepSign = 0.0f;
                    }
                } else {
                    double distToStart = this.progress * len;
                    double distToEnd = (1.0 - this.progress) * len;
                    double snapStart = getSnapZoneForEnd(startBX, startBY, startBZ, endBX, endBY, endBZ, len);
                    double snapEnd = getSnapZoneForEnd(endBX, endBY, endBZ, startBX, startBY, startBZ, len);
                    if (distToStart <= snapStart && distToStart <= distToEnd) {
                        this.state = STATE_PARKED;
                        rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                    } else if (distToEnd <= snapEnd) {
                        this.state = STATE_PARKED;
                        flipAnchorOrientation();
                        rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                    } else {
                        double[] tan = getCableTangent(this.progress);
                        if (tan[1] > 0.04 || (Math.abs(tan[1]) <= 0.04 && this.progress < 0.5)) {
                            flipAnchorOrientation();
                        }
                        double arriveT = computeArriveProgress();
                        if (this.progress < arriveT - (0.35 / len)) {
                            this.state = STATE_MOVING;
                            this.launchProgress = this.progress;
                            this.targetProgress = -1.0;
                            this.speed = Math.max(0.18, this.reinforced ? 0.24 : 0.18);
                            this.sidestep = 0.0f;
                            this.prevSidestep = 0.0f;
                            this.targetSidestep = 0.0f;
                            this.lockedSidestepSign = 0.0f;
                        } else {
                            flipAnchorOrientation();
                            this.state = STATE_PARKED;
                            this.speed = 0.0;
                            this.targetProgress = -1.0;
                            rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                        }
                    }
                }
            } else {
                this.midCableParked = true;
                this.state = STATE_PARKED;
                this.speed = 0.0;
                this.targetProgress = -1.0;
                separateOverlappingParked(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
            }
            syncDataToClient();
            // Re-flow both anchor queues: closes the gap the pulled pulley left behind, slots it in where it was
            // released (queues are ordered by position) and settles pulleys the magnet pushed along.
            rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
            rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
        }
    }

    /** Unpins the pulleys that the held pulley 'ownerId' pushed (another player's push keeps its pins). */
    private static void clearMagnetPins(World world, int ax, int ay, int az, int bx, int by, int bz, int ownerId) {
        for (EntityZiplineCargo c : findAllCargoOnCable(world, ax, ay, az, bx, by, bz)) {
            if (c.magnetPinOwner == ownerId) {
                c.magnetPinTicks = 0;
                c.magnetPinOwner = -1;
            }
        }
    }

    private void flipAnchorOrientation() {
        int tmpX = startBX, tmpY = startBY, tmpZ = startBZ, tmpSlot = slotA;
        this.startBX = endBX;
        this.startBY = endBY;
        this.startBZ = endBZ;
        this.slotA = slotB;
        this.endBX = tmpX;
        this.endBY = tmpY;
        this.endBZ = tmpZ;
        this.slotB = tmpSlot;
        this.progress = Math.max(0.015, Math.min(0.985, 1.0 - this.progress));
        recomputeLength();
        double[] tan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
        this.yRotO = this.yRot;
    }

    private void spawnDroppedStack(ItemStack stack, double vx, double vy, double vz) {
        if (stack == null || stack.stackSize <= 0 || this.world.isClientSide) {
            return;
        }
        EntityItem item = new EntityItem(this.world, this.x, this.y - 0.2, this.z, stack);
        item.xd = vx + (this.random.nextDouble() - 0.5) * 0.06;
        item.yd = vy;
        item.zd = vz + (this.random.nextDouble() - 0.5) * 0.06;
        item.pickupDelay = 10;
        this.world.entityJoinedWorld(item);
    }

    private void dropOnlySlot(int slotIdx, double vx, double vy, double vz) {
        if (this.world.isClientSide) {
            return;
        }
        if (slotIdx == 2) {
            if (this.cargoType2 == CARGO_CHEST) {
                if (this.displayStack2 != null) {
                    spawnDroppedStack(this.displayStack2.copy(), vx, vy, vz);
                }
                for (int i = 0; i < this.chestItems2.length; i++) {
                    if (this.chestItems2[i] != null && this.chestItems2[i].stackSize > 0) {
                        spawnDroppedStack(this.chestItems2[i].copy(), vx, vy, vz);
                        this.chestItems2[i] = null;
                    }
                }
            } else if (this.cargoType2 == CARGO_ITEM && this.displayStack2 != null) {
                spawnDroppedStack(this.displayStack2.copy(), vx, vy, vz);
            }
            this.cargoType2 = CARGO_EMPTY;
            this.displayStack2 = null;
            this.cargo3D2 = false;
        } else {
            if (this.cargoType == CARGO_CHEST) {
                if (this.displayStack != null) {
                    spawnDroppedStack(this.displayStack.copy(), vx, vy, vz);
                }
                for (int i = 0; i < this.chestItems.length; i++) {
                    if (this.chestItems[i] != null && this.chestItems[i].stackSize > 0) {
                        spawnDroppedStack(this.chestItems[i].copy(), vx, vy, vz);
                        this.chestItems[i] = null;
                    }
                }
            } else if (this.cargoType == CARGO_ITEM && this.displayStack != null) {
                spawnDroppedStack(this.displayStack.copy(), vx, vy, vz);
            }
            this.cargoType = CARGO_EMPTY;
            this.displayStack = null;
            this.cargo3D = false;
        }
        this.mergedDoubleChest = false;
    }

    private void dropOnlyCargo(double vx, double vy, double vz) {
        dropOnlySlot(2, vx, vy, vz);
        dropOnlySlot(1, vx, vy, vz);
    }

    private void dropPulleyItem(double vx, double vy, double vz) {
        if (this.world.isClientSide) {
            return;
        }
        ItemStack pulleyStack = EntityZiplineTrolley.makePulleyStack(this.reinforced, this.doubleCarrier, this.pulleyDamage);
        spawnDroppedStack(pulleyStack, vx, vy, vz);
    }

    private void dropAllContents(double vx, double vy, double vz) {
        if (this.world.isClientSide) {
            return;
        }
        dropPulleyItem(vx, vy, vz);
        dropOnlyCargo(vx, vy, vz);
    }

    // --- Container Implementation ---

    @Override
    public int getContainerSize() {
        return this.chestItems.length;
    }

    @Override
    public ItemStack getItem(int index) {
        if (index < 0 || index >= this.chestItems.length) {
            return null;
        }
        return this.chestItems[index];
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        if (index < 0 || index >= this.chestItems.length || this.chestItems[index] == null) {
            return null;
        }
        if (this.chestItems[index].stackSize <= count) {
            ItemStack item = this.chestItems[index];
            this.chestItems[index] = null;
            setChanged();
            return item;
        }
        ItemStack split = this.chestItems[index].splitStack(count);
        if (this.chestItems[index].stackSize <= 0) {
            this.chestItems[index] = null;
        }
        setChanged();
        return split;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (index < 0 || index >= this.chestItems.length) {
            return;
        }
        this.chestItems[index] = stack;
        if (stack != null && stack.stackSize > getMaxStackSize()) {
            stack.stackSize = getMaxStackSize();
        }
        setChanged();
    }

    @Override
    public String getNameTranslationKey() {
        return "container.bta_zipline.cargo_chest.name";
    }

    @Override
    public int getMaxStackSize() {
        return 64;
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return !this.removed
            && this.state == STATE_PARKED
            && this.cargoType == CARGO_CHEST
            && player.distanceToSqr(this) <= 64.0;
    }

    @Override
    public void sortContainer() {
        InventorySorter.sortInventory(this.chestItems);
    }

    private class Hook2ChestContainer implements Container {
        @Override
        public int getContainerSize() {
            return chestItems2.length;
        }

        @Override
        public ItemStack getItem(int index) {
            return (index >= 0 && index < chestItems2.length) ? chestItems2[index] : null;
        }

        @Override
        public ItemStack removeItem(int index, int count) {
            if (index < 0 || index >= chestItems2.length || chestItems2[index] == null) {
                return null;
            }
            if (chestItems2[index].stackSize <= count) {
                ItemStack item = chestItems2[index];
                chestItems2[index] = null;
                setChanged();
                return item;
            }
            ItemStack split = chestItems2[index].splitStack(count);
            if (chestItems2[index].stackSize <= 0) {
                chestItems2[index] = null;
            }
            setChanged();
            return split;
        }

        @Override
        public void setItem(int index, ItemStack stack) {
            if (index < 0 || index >= chestItems2.length) {
                return;
            }
            chestItems2[index] = stack;
            if (stack != null && stack.stackSize > getMaxStackSize()) {
                stack.stackSize = getMaxStackSize();
            }
            setChanged();
        }

        @Override
        public String getNameTranslationKey() {
            return "container.bta_zipline.cargo_chest.name";
        }

        @Override
        public int getMaxStackSize() {
            return 64;
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return !removed
                && state == STATE_PARKED
                && cargoType2 == CARGO_CHEST
                && player.distanceToSqr(EntityZiplineCargo.this) <= 64.0;
        }

        @Override
        public void sortContainer() {
            InventorySorter.sortInventory(chestItems2);
        }
    }

    // --- NBT Persistence ---

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("StartX", startBX);
        tag.putInt("StartY", startBY);
        tag.putInt("StartZ", startBZ);
        tag.putInt("EndX", endBX);
        tag.putInt("EndY", endBY);
        tag.putInt("EndZ", endBZ);
        tag.putInt("SlotA", slotA);
        tag.putInt("SlotB", slotB);
        tag.putInt("Tension", tension);
        tag.putInt("CargoState", state);
        tag.putInt("CargoType", cargoType);
        tag.putInt("CargoType2", cargoType2);
        tag.putBoolean("Reinforced", reinforced);
        tag.putBoolean("DoubleCarrier", doubleCarrier);
        tag.putBoolean("MergedDoubleChest", mergedDoubleChest);
        tag.putBoolean("MidCableParked", midCableParked);
        tag.putBoolean("MagnetHeld", beingPulled);
        tag.putBoolean("Cargo3D", cargo3D);
        tag.putBoolean("Cargo3D2", cargo3D2);
        tag.putInt("PulleyDamage", pulleyDamage);
        tag.putFloat("CargoYaw", cargoFacingYaw);
        tag.putFloat("CargoYaw2", cargoFacingYaw2);
        tag.putDouble("Progress", progress);
        tag.putDouble("LaunchProgress", launchProgress);
        tag.putDouble("Speed", speed);

        if (this.displayStack != null) {
            CompoundTag itemTag = new CompoundTag();
            this.displayStack.writeToNBT(itemTag);
            tag.put("DisplayItem", itemTag);
        }
        if (this.displayStack2 != null) {
            CompoundTag itemTag2 = new CompoundTag();
            this.displayStack2.writeToNBT(itemTag2);
            tag.put("DisplayItem2", itemTag2);
        }

        ListTag chestList = new ListTag();
        for (int i = 0; i < this.chestItems.length; i++) {
            if (this.chestItems[i] != null) {
                CompoundTag slotTag = new CompoundTag();
                slotTag.putByte("Slot", (byte) i);
                this.chestItems[i].writeToNBT(slotTag);
                chestList.addTag(slotTag);
            }
        }
        tag.put("ChestItems", chestList);

        ListTag chestList2 = new ListTag();
        for (int i = 0; i < this.chestItems2.length; i++) {
            if (this.chestItems2[i] != null) {
                CompoundTag slotTag = new CompoundTag();
                slotTag.putByte("Slot", (byte) i);
                this.chestItems2[i].writeToNBT(slotTag);
                chestList2.addTag(slotTag);
            }
        }
        tag.put("ChestItems2", chestList2);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        this.startBX = tag.getInteger("StartX");
        this.startBY = tag.getInteger("StartY");
        this.startBZ = tag.getInteger("StartZ");
        this.endBX = tag.getInteger("EndX");
        this.endBY = tag.getInteger("EndY");
        this.endBZ = tag.getInteger("EndZ");
        this.slotA = tag.containsKey("SlotA") ? tag.getInteger("SlotA") : -1;
        this.slotB = tag.containsKey("SlotB") ? tag.getInteger("SlotB") : -1;
        this.tension = tag.containsKey("Tension") ? ZiplineMath.clampTension(tag.getInteger("Tension")) : ZiplineMath.TENSION_NORMAL;
        this.state = tag.getInteger("CargoState");
        this.cargoType = tag.getInteger("CargoType");
        this.cargoType2 = tag.containsKey("CargoType2") ? tag.getInteger("CargoType2") : CARGO_EMPTY;
        this.reinforced = tag.containsKey("Reinforced") && tag.getBoolean("Reinforced");
        this.doubleCarrier = tag.containsKey("DoubleCarrier") && tag.getBoolean("DoubleCarrier");
        this.mergedDoubleChest = tag.containsKey("MergedDoubleChest") && tag.getBoolean("MergedDoubleChest");
        this.midCableParked = tag.containsKey("MidCableParked") && tag.getBoolean("MidCableParked");
        this.resyncWasHeld = tag.containsKey("MagnetHeld") && tag.getBoolean("MagnetHeld");
        this.cargo3D = tag.containsKey("Cargo3D") && tag.getBoolean("Cargo3D");
        this.cargo3D2 = tag.containsKey("Cargo3D2") && tag.getBoolean("Cargo3D2");
        this.pulleyDamage = tag.containsKey("PulleyDamage") ? tag.getInteger("PulleyDamage") : 0;
        this.cargoFacingYaw = tag.getFloat("CargoYaw");
        this.cargoFacingYaw2 = tag.containsKey("CargoYaw2") ? tag.getFloat("CargoYaw2") : 0.0f;
        this.progress = tag.getDouble("Progress");
        this.launchProgress = tag.containsKey("LaunchProgress") ? tag.getDouble("LaunchProgress") : this.progress;
        this.speed = tag.getDouble("Speed");

        if (tag.containsKey("DisplayItem")) {
            this.displayStack = ItemStack.readItemStackFromNbt(tag.getCompound("DisplayItem"));
        } else {
            this.displayStack = null;
        }
        if (tag.containsKey("DisplayItem2")) {
            this.displayStack2 = ItemStack.readItemStackFromNbt(tag.getCompound("DisplayItem2"));
        } else {
            this.displayStack2 = null;
        }

        for (int i = 0; i < this.chestItems.length; i++) {
            this.chestItems[i] = null;
        }
        if (tag.containsKey("ChestItems")) {
            ListTag chestList = tag.getList("ChestItems");
            for (int i = 0; i < chestList.tagCount(); i++) {
                CompoundTag slotTag = (CompoundTag) chestList.tagAt(i);
                int slot = slotTag.getByte("Slot") & 0xFF;
                if (slot < this.chestItems.length) {
                    this.chestItems[slot] = ItemStack.readItemStackFromNbt(slotTag);
                }
            }
        }

        for (int i = 0; i < this.chestItems2.length; i++) {
            this.chestItems2[i] = null;
        }
        if (tag.containsKey("ChestItems2")) {
            ListTag chestList2 = tag.getList("ChestItems2");
            for (int i = 0; i < chestList2.tagCount(); i++) {
                CompoundTag slotTag = (CompoundTag) chestList2.tagAt(i);
                int slot = slotTag.getByte("Slot") & 0xFF;
                if (slot < this.chestItems2.length) {
                    this.chestItems2[slot] = ItemStack.readItemStackFromNbt(slotTag);
                }
            }
        }

        recomputeLength();
        this.queueResyncTicks = 20;
        syncDataToClient();
    }
}
