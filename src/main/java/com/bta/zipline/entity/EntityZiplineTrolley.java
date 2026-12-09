package com.bta.zipline.entity;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.ZiplineOffhandHelper;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import java.util.List;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.EntityItem;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;

public class EntityZiplineTrolley extends Entity {
    private static final String TAG_WEAR_FRAC = "ZiplineWearFrac";

    private static final int DATA_START_X = 16;
    private static final int DATA_START_Y = 17;
    private static final int DATA_START_Z = 18;
    private static final int DATA_END_X = 19;
    private static final int DATA_END_Y = 20;
    private static final int DATA_END_Z = 21;
    private static final int DATA_PROGRESS = 22;
    private static final int DATA_SPEED = 23;
    private static final int DATA_FLAGS = 24;
    private static final int DATA_ORIGIN = 25;
    private static final int DATA_CARRIED_ITEM = 26;

    private int startBX;
    private int startBY;
    private int startBZ;
    private int endBX;
    private int endBY;
    private int endBZ;
    private int slotA = -1;
    private int slotB = -1;
    private int tension = ZiplineMath.TENSION_NORMAL;

    private double progress;
    private double speed;
    private double totalLength;
    private boolean usingPulley = true;
    private boolean reinforced = false;
    private boolean doubleCarrier = false;
    private boolean fromParkedCargo = false;
    private int parkedPulleyDamage = 0;
    private boolean stopped = false;
    private boolean mountedIdle = false;
    private boolean stoppedAtEnd = false;
    private boolean stoppedAtQueue = false;
    private boolean clearedQueueOverride = false;

    private int carriedCargoType = 0;
    private ItemStack carriedDisplayStack = null;
    private final ItemStack[] carriedChestItems = new ItemStack[27];
    private boolean carriedOnRear = false;
    private boolean riderOnRear = false;
    private boolean carried3D = false;

    private ItemStack attachedPulleyStack = null;
    private boolean pulleyFromOffhand = false;
    private int pulleyOriginSlot = -1;
    private int syncedOriginSlot = -1;

    private int warmUpTicks;
    private int soundCooldown;
    private int handBurnTicks;
    private int reverseCooldown;
    private float prevForwardInput;
    private float remoteForwardInput;
    private boolean remoteJumpPressed;
    private boolean ignoreBackBrakeUntilRelease = false;
    private boolean vacatedStartQueue = false;
    private double durabilityAccum;
    private int lastSyncedCarriedId = -1;
    private int lastSyncedCarriedCount = -1;
    private int lastSyncedCarriedMeta = -1;

    public EntityZiplineTrolley(World world) {
        super(world);
        this.noPhysics = true;
        this.setSize(0.4f, 0.4f);
        this.viewScale = 4.0;
        this.speed = ZiplineConfig.minSpeed;
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, initialSpeed, usingPulley, false, false, 0, null, false, -1);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced,
                                boolean fromParkedCargo, int parkedPulleyDamage) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, initialSpeed, usingPulley, reinforced, fromParkedCargo, parkedPulleyDamage,
            null, false, -1);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced,
                                boolean fromParkedCargo, int parkedPulleyDamage,
                                ItemStack attachedPulleyStack,
                                boolean pulleyFromOffhand,
                                int pulleyOriginSlot) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, initialSpeed, usingPulley, reinforced, false, fromParkedCargo, parkedPulleyDamage,
            attachedPulleyStack, pulleyFromOffhand, pulleyOriginSlot);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced, boolean doubleCarrier,
                                boolean fromParkedCargo, int parkedPulleyDamage,
                                ItemStack attachedPulleyStack,
                                boolean pulleyFromOffhand,
                                int pulleyOriginSlot) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, initialSpeed, usingPulley, reinforced, doubleCarrier,
            fromParkedCargo, parkedPulleyDamage, attachedPulleyStack, pulleyFromOffhand, pulleyOriginSlot,
            0, null, null, false);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced, boolean doubleCarrier,
                                boolean fromParkedCargo, int parkedPulleyDamage,
                                ItemStack attachedPulleyStack,
                                boolean pulleyFromOffhand,
                                int pulleyOriginSlot,
                                int carriedCargoType,
                                ItemStack carriedDisplayStack,
                                ItemStack[] carriedChestItems,
                                boolean carriedOnRear) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, initialSpeed, usingPulley, reinforced, doubleCarrier,
            fromParkedCargo, parkedPulleyDamage, attachedPulleyStack, pulleyFromOffhand, pulleyOriginSlot,
            carriedCargoType, carriedDisplayStack, carriedChestItems, carriedOnRear, false);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced, boolean doubleCarrier,
                                boolean fromParkedCargo, int parkedPulleyDamage,
                                ItemStack attachedPulleyStack,
                                boolean pulleyFromOffhand,
                                int pulleyOriginSlot,
                                int carriedCargoType,
                                ItemStack carriedDisplayStack,
                                ItemStack[] carriedChestItems,
                                boolean carriedOnRear,
                                boolean riderOnRear) {
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension,
            initialProgress, initialSpeed, usingPulley, reinforced, doubleCarrier,
            fromParkedCargo, parkedPulleyDamage, attachedPulleyStack, pulleyFromOffhand, pulleyOriginSlot,
            carriedCargoType, carriedDisplayStack, carriedChestItems, carriedOnRear, riderOnRear, false);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced, boolean doubleCarrier,
                                boolean fromParkedCargo, int parkedPulleyDamage,
                                ItemStack attachedPulleyStack,
                                boolean pulleyFromOffhand,
                                int pulleyOriginSlot,
                                int carriedCargoType,
                                ItemStack carriedDisplayStack,
                                ItemStack[] carriedChestItems,
                                boolean carriedOnRear,
                                boolean riderOnRear,
                                boolean carried3D) {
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
        this.progress = Math.max(0.01, Math.min(0.95, initialProgress));
        this.speed = initialSpeed;
        this.usingPulley = usingPulley;
        this.reinforced = usingPulley && reinforced;
        this.doubleCarrier = usingPulley && doubleCarrier;
        this.fromParkedCargo = usingPulley && fromParkedCargo;
        this.parkedPulleyDamage = this.reinforced ? 0 : Math.max(0, parkedPulleyDamage);
        this.attachedPulleyStack = (usingPulley && !fromParkedCargo && attachedPulleyStack != null) ? attachedPulleyStack : null;
        this.pulleyFromOffhand = pulleyFromOffhand;
        this.pulleyOriginSlot = pulleyOriginSlot;
        this.syncedOriginSlot = (usingPulley && !fromParkedCargo) ? (pulleyFromOffhand ? -2 : pulleyOriginSlot) : -1;

        this.carriedCargoType = this.doubleCarrier ? Math.max(0, carriedCargoType) : 0;
        this.carriedDisplayStack = (this.carriedCargoType != 0 && carriedDisplayStack != null) ? carriedDisplayStack.copy() : null;
        this.carriedOnRear = this.doubleCarrier && carriedOnRear;
        this.riderOnRear = this.doubleCarrier && riderOnRear;
        this.carried3D = this.carriedCargoType == EntityZiplineCargo.CARGO_ITEM && carried3D;
        if (this.carriedCargoType != 0 && carriedChestItems != null) {
            int n = Math.min(this.carriedChestItems.length, carriedChestItems.length);
            for (int i = 0; i < n; i++) {
                this.carriedChestItems[i] = carriedChestItems[i] != null ? carriedChestItems[i].copy() : null;
            }
        }

        if (this.attachedPulleyStack != null && this.attachedPulleyStack.getData() != null
                && this.attachedPulleyStack.getData().containsKey(TAG_WEAR_FRAC)) {
            this.durabilityAccum = this.attachedPulleyStack.getData().getDouble(TAG_WEAR_FRAC);
        }

        recomputeLength();

        if (ZiplineConfig.mountStartMode == 1) {
            this.stopped = true;
            this.mountedIdle = true;
            this.speed = 0.0;
            if (initialProgress <= 0.03) {
                double minClear = (this.doubleCarrier ? 1.05 : 0.72) / this.totalLength;
                this.progress = Math.max(this.progress, Math.min(0.45, minClear));
            }
        }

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

    public boolean isUsingPulley() {
        return this.usingPulley;
    }

    public boolean isReinforced() {
        return this.reinforced;
    }

    public boolean isDoubleCarrier() {
        return this.doubleCarrier;
    }

    public int getPulleyOriginSlotSynced() {
        return this.syncedOriginSlot;
    }

    public boolean isStopped() {
        return this.stopped;
    }

    public int getCarriedCargoType() {
        return this.carriedCargoType;
    }

    public ItemStack getCarriedDisplayStack() {
        return this.carriedDisplayStack;
    }

    public boolean isCarriedOnRear() {
        return this.carriedOnRear;
    }

    public boolean isRiderOnRear() {
        return this.riderOnRear;
    }

    public boolean isCarried3D() {
        return this.carried3D;
    }

    public void setRideInput(float forwardInput, boolean jumpPressed) {
        this.remoteForwardInput = Math.max(-1.0f, Math.min(1.0f, forwardInput));
        this.remoteJumpPressed = jumpPressed;
    }

    public boolean isStoppedAtEnd() {
        return this.stoppedAtEnd;
    }

    public double getCurrentSpeed() {
        return this.speed;
    }

    public double getHalfWidth() {
        return EntityZiplineCargo.halfWidthFor(this.carriedCargoType, this.doubleCarrier);
    }

    public double getCenterProgressAlong(int fromX, int fromY, int fromZ) {
        double centerT = getMidpointProgress();
        if (this.startBX == fromX && this.startBY == fromY && this.startBZ == fromZ) {
            return centerT;
        }
        return 1.0 - centerT;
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

    public static ItemStack makePulleyStack(boolean reinforced, boolean doubleCarrier, int damage) {
        if (reinforced) {
            return new ItemStack(doubleCarrier ? ZiplineMod.ZIPLINE_PULLEY_DOUBLE_REINFORCED : ZiplineMod.ZIPLINE_PULLEY_REINFORCED, 1);
        }
        return new ItemStack(doubleCarrier ? ZiplineMod.ZIPLINE_PULLEY_DOUBLE : ZiplineMod.ZIPLINE_PULLEY, 1, Math.max(0, damage));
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
        double span = Math.max(8.0, ZiplineConfig.maxCableLength + 10.0);
        AABB box = AABB.getTemporaryBB(
            Math.min(ax, bx) - span, Math.min(ay, by) - 16.0, Math.min(az, bz) - span,
            Math.max(ax, bx) + span, Math.max(ay, by) + 16.0, Math.max(az, bz) + span
        );
        for (EntityZiplineTrolley t : world.getEntitiesWithinAABB(EntityZiplineTrolley.class, box)) {
            if (t != null && !t.removed && t.matchesCable(ax, ay, az, bx, by, bz)) {
                t.tension = clamped;
                t.refreshLinkMetadata();
                double[] pos = t.getCablePoint(t.progress);
                t.setPos(pos[0], pos[1], pos[2]);
                t.positionRider();
                t.syncDataToClient();
            }
        }
    }

    private void refreshLinkMetadata() {
        if (this.world == null || !this.world.isBlockLoaded(startBX, startBY, startBZ)) {
            return;
        }
        TileEntity te = this.world.getTileEntity(startBX, startBY, startBZ);
        if (te instanceof TileEntityZiplineAnchor) {
            TileEntityZiplineAnchor anchor = (TileEntityZiplineAnchor) te;
            AnchorLink link = anchor.getLink(endBX, endBY, endBZ);
            if (link != null) {
                this.tension = link.tension;
                this.slotA = anchor.getEffectiveSlot(link);
                this.slotB = anchor.getPartnerSlot(endBX, endBY, endBZ, startBX, startBY, startBZ);
                recomputeLength();
            }
        }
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
    protected void defineSynchedData() {
        this.entityData.define(DATA_START_X, 0, Integer.class);
        this.entityData.define(DATA_START_Y, 0, Integer.class);
        this.entityData.define(DATA_START_Z, 0, Integer.class);
        this.entityData.define(DATA_END_X, 0, Integer.class);
        this.entityData.define(DATA_END_Y, 0, Integer.class);
        this.entityData.define(DATA_END_Z, 0, Integer.class);
        this.entityData.define(DATA_PROGRESS, 0, Integer.class);
        this.entityData.define(DATA_SPEED, 0, Integer.class);
        this.entityData.define(DATA_FLAGS, 1, Integer.class);
        this.entityData.define(DATA_ORIGIN, -1, Integer.class);
        this.entityData.define(DATA_CARRIED_ITEM, null, ItemStack.class);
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
        int flags = (this.usingPulley ? 1 : 0)
            | (((this.slotA + 1) & 0x7) << 1)
            | (((this.slotB + 1) & 0x7) << 4)
            | ((this.tension & 0x3) << 7)
            | ((this.reinforced ? 1 : 0) << 9)
            | ((this.stopped ? 1 : 0) << 10)
            | ((this.doubleCarrier ? 1 : 0) << 11)
            | ((this.carriedCargoType & 0x7) << 12)
            | ((this.carriedOnRear ? 1 : 0) << 15)
            | ((this.riderOnRear ? 1 : 0) << 16)
            | ((this.mountedIdle ? 1 : 0) << 17)
            | ((this.stoppedAtEnd ? 1 : 0) << 18)
            | ((this.carried3D ? 1 : 0) << 19);
        this.entityData.set(DATA_FLAGS, flags);
        this.entityData.set(DATA_ORIGIN, this.syncedOriginSlot);
        int curId = (this.carriedDisplayStack != null) ? this.carriedDisplayStack.itemID : -1;
        int curCnt = (this.carriedDisplayStack != null) ? this.carriedDisplayStack.stackSize : -1;
        int curMeta = (this.carriedDisplayStack != null) ? this.carriedDisplayStack.getMetadata() : -1;
        if (curId != this.lastSyncedCarriedId || curCnt != this.lastSyncedCarriedCount || curMeta != this.lastSyncedCarriedMeta) {
            this.lastSyncedCarriedId = curId;
            this.lastSyncedCarriedCount = curCnt;
            this.lastSyncedCarriedMeta = curMeta;
            this.entityData.set(DATA_CARRIED_ITEM, this.carriedDisplayStack != null ? this.carriedDisplayStack.copy() : null);
        }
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
        this.usingPulley = (flags & 1) != 0;
        this.slotA = ((flags >> 1) & 0x7) - 1;
        this.slotB = ((flags >> 4) & 0x7) - 1;
        this.tension = ZiplineMath.clampTension((flags >> 7) & 0x3);
        this.reinforced = ((flags >> 9) & 0x1) != 0;
        this.stopped = ((flags >> 10) & 0x1) != 0;
        this.doubleCarrier = ((flags >> 11) & 0x1) != 0;
        this.carriedCargoType = (flags >> 12) & 0x7;
        this.carriedOnRear = ((flags >> 15) & 0x1) != 0;
        this.riderOnRear = ((flags >> 16) & 0x1) != 0;
        this.mountedIdle = ((flags >> 17) & 0x1) != 0;
        this.stoppedAtEnd = ((flags >> 18) & 0x1) != 0;
        this.carried3D = ((flags >> 19) & 0x1) != 0;
        this.syncedOriginSlot = this.entityData.getInt(DATA_ORIGIN);
        this.carriedDisplayStack = this.entityData.getItemStack(DATA_CARRIED_ITEM);
    }

    @Override
    protected boolean makeStepSound() {
        return false;
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(Entity attacker, int damage, DamageType type) {
        return false;
    }

    @Override
    protected void causeFallDamage(float distance) {
    }

    @Override
    public float getYRotDelta() {
        return 0.0f;
    }

    @Override
    public float getXRotDelta() {
        return 0.0f;
    }

    @Override
    public double getRideHeight() {
        return -1.70;
    }

    @Override
    public void positionRider() {
        if (this.passenger == null) {
            return;
        }
        double riderFrameOffsetY = 0.0;
        if (this.usingPulley && this.doubleCarrier) {
            double pitchRad = Math.toRadians(getCanonicalPitchDeg());
            double dirSign = this.riderOnRear ? 1.0 : -1.0;
            double carriageShiftY = dirSign * 0.34 * Math.sin(pitchRad);
            double minWheelY = -0.34 * Math.abs(Math.sin(pitchRad));
            double beamTopY = Math.min(-0.25, minWheelY - 0.10);
            double beamBotY = beamTopY - 0.06;
            riderFrameOffsetY = carriageShiftY + (beamBotY + 0.31);
        }
        double baseFeetDelta = this.usingPulley ? (this.doubleCarrier ? -2.36 : -2.28) : -2.20;
        double riderY = (this.passenger instanceof Player)
            ? (this.y + baseFeetDelta + riderFrameOffsetY + this.passenger.heightOffset)
            : (this.y + getRideHeight() + this.passenger.getRidingHeight());
        this.passenger.setPos(this.x, riderY, this.z);
        this.passenger.fallDistance = 0.0f;
    }

    private static boolean canStopAtSlope(double tangentY) {
        int mode = ZiplineConfig.stopMode;
        if (mode >= 2) {
            return true;
        }
        if (mode == 1) {
            return Math.abs(tangentY) <= 0.30;
        }
        return false;
    }

    private void reverseDirection(double startSpeed) {
        int tmpX = this.startBX, tmpY = this.startBY, tmpZ = this.startBZ, tmpSlot = this.slotA;
        this.startBX = this.endBX;
        this.startBY = this.endBY;
        this.startBZ = this.endBZ;
        this.slotA = this.slotB;
        this.endBX = tmpX;
        this.endBY = tmpY;
        this.endBZ = tmpZ;
        this.slotB = tmpSlot;

        this.progress = Math.max(0.02, Math.min(0.98, 1.0 - this.progress));
        this.stopped = false;
        this.mountedIdle = false;
        this.stoppedAtEnd = false;
        this.stoppedAtQueue = false;
        this.clearedQueueOverride = false;
        this.vacatedStartQueue = false;
        this.speed = startSpeed;
        this.reverseCooldown = 10;

        double[] nextTan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(nextTan[2], nextTan[0]) * 180.0 / Math.PI) - 90.0f;
        syncDataToClient();

        float vol = ZiplineConfig.getEffectiveVolume(0.50f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.attach", vol, 1.2f
            );
        }
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.yRotO = this.yRot;
        this.xRotO = this.xRot;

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
                spawnCarriedLanternParticles();
            }
            return;
        }

        if (this.passenger == null || this.passenger.removed) {
            double[] tan = getCableTangent(this.progress);
            returnBoundPulley(this.passenger, true, tan);
            returnParkedPulleyIfNeeded(true);
            this.remove();
            reflowQueuesAfterStop(this.stopped);
            return;
        }

        this.warmUpTicks++;
        if (this.reverseCooldown > 0) {
            this.reverseCooldown--;
        }

        if (!areAnchorsValid()) {
            dismountSafely(0.15, false);
            return;
        }

        if (this.warmUpTicks % 5 == 0) {
            refreshLinkMetadata();
        } else if (totalLength <= 1.0) {
            recomputeLength();
        }

        spawnCarriedLanternParticles();

        double[] tangent = getCableTangent(this.progress);

        float forwardInput = 0.0f;
        boolean jumpPressed = false;
        double lookDot = 1.0;
        if (this.passenger instanceof Player) {
            Player p = (Player) this.passenger;
            forwardInput = this.remoteForwardInput;
            jumpPressed = this.remoteJumpPressed;
            Vec3 look = p.getLookAngle();
            double horizLook = Math.hypot(look.x, look.z);
            double horizTan = Math.hypot(tangent[0], tangent[2]);
            if (horizLook > 1.0e-4 && horizTan > 1.0e-4) {
                lookDot = (look.x * tangent[0] + look.z * tangent[2]) / (horizLook * horizTan);
            }
        }

        if (this.warmUpTicks > 5 && jumpPressed) {
            dismountSafely(0.42, true);
            return;
        }

        double reinforcedMult = (this.usingPulley && this.reinforced) ? 1.12 : 1.0;
        double tensionMult = ZiplineMath.getSpeedMultiplier(this.tension) * reinforcedMult;
        double effectiveMaxSpeed = (this.usingPulley
            ? ZiplineConfig.maxSpeed
            : Math.max(0.22, ZiplineConfig.maxSpeed * 0.55)) * tensionMult;
        double effectiveMinSpeed = (this.usingPulley
            ? ZiplineConfig.minSpeed
            : Math.max(0.14, ZiplineConfig.minSpeed * 0.65)) * tensionMult;

        if (forwardInput >= -0.1f) {
            this.ignoreBackBrakeUntilRelease = false;
        }
        boolean hasCableBehind = (this.progress * this.totalLength) > (this.doubleCarrier ? 1.8 : 1.4);
        boolean canStopHere = canStopAtSlope(tangent[1]) || this.stoppedAtQueue || this.mountedIdle || this.stoppedAtEnd;
        boolean freshBackPress = forwardInput < -0.1f && this.prevForwardInput >= -0.1f;

        if (this.stopped) {
            if (this.stoppedAtEnd) {
                boolean lookBackW = forwardInput > 0.1f && lookDot < -0.15 && this.reverseCooldown <= 0;
                boolean tapBackS = freshBackPress && this.reverseCooldown <= 0;
                if (lookBackW || tapBackS) {
                    this.stoppedAtEnd = false;
                    this.stopped = false;
                    if (tapBackS) {
                        this.ignoreBackBrakeUntilRelease = true;
                    }
                    EntityZiplineCargo.rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                    EntityZiplineCargo.rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
                    reverseDirection(Math.max(0.14, effectiveMinSpeed * 0.65));
                    this.prevForwardInput = forwardInput;
                    return;
                }
                this.speed = 0.0;
                double[] holdPos = getCablePoint(this.progress);
                this.setPos(holdPos[0], holdPos[1], holdPos[2]);
                syncDataToClient();
                this.prevForwardInput = forwardInput;
                return;
            }
            if (!canStopHere) {
                this.stopped = false;
                this.mountedIdle = false;
                this.stoppedAtQueue = false;
                // no longer standing still: the queues laid out around this rider close up again
                EntityZiplineCargo.rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                EntityZiplineCargo.rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
                if (ZiplineConfig.stopMode == 1 && tangent[1] > 0.30 && this.reverseCooldown <= 0) {
                    reverseDirection(0.10);
                    this.prevForwardInput = forwardInput;
                    return;
                }
                this.speed = 0.08;
            } else if (forwardInput > 0.1f) {
                if (lookDot < -0.25 && this.reverseCooldown <= 0 && hasCableBehind) {
                    reverseDirection(Math.max(0.14, effectiveMinSpeed * 0.65));
                    this.prevForwardInput = forwardInput;
                    return;
                }
                if (this.stoppedAtQueue) {
                    if (this.prevForwardInput > 0.1f) {
                        this.speed = 0.0;
                        double[] holdPos = getCablePoint(this.progress);
                        this.setPos(holdPos[0], holdPos[1], holdPos[2]);
                        syncDataToClient();
                        this.prevForwardInput = forwardInput;
                        return;
                    }
                    this.stoppedAtQueue = false;
                    this.clearedQueueOverride = true;
                }
                this.mountedIdle = false;
                this.stopped = false;
                this.speed = Math.max(0.12, effectiveMinSpeed * 0.55);
                EntityZiplineCargo.rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                EntityZiplineCargo.rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
            } else if (freshBackPress && this.reverseCooldown <= 0 && hasCableBehind) {
                this.mountedIdle = false;
                this.stopped = false;
                this.ignoreBackBrakeUntilRelease = true;
                EntityZiplineCargo.rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                EntityZiplineCargo.rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
                reverseDirection(Math.max(0.14, effectiveMinSpeed * 0.65));
                this.prevForwardInput = forwardInput;
                return;
            } else {
                this.speed = 0.0;
                double[] holdPos = getCablePoint(this.progress);
                this.setPos(holdPos[0], holdPos[1], holdPos[2]);
                syncDataToClient();
                this.prevForwardInput = forwardInput;
                return;
            }
        }

        boolean lookingBackForwardKey = forwardInput > 0.1f && lookDot < -0.35 && this.reverseCooldown <= 0;
        if (lookingBackForwardKey) {
            this.speed -= 0.075;
            if (this.speed <= 0.16) {
                reverseDirection(Math.max(0.14, effectiveMinSpeed * 0.65));
                this.prevForwardInput = forwardInput;
                return;
            }
        } else if (forwardInput < -0.1f && !this.ignoreBackBrakeUntilRelease) {
            this.speed = this.speed * 0.80 - 0.015;
            if (canStopHere && this.speed <= 0.045) {
                this.stopped = true;
                this.speed = 0.0;
                this.passenger.fallDistance = 0.0f;
                syncDataToClient();
                EntityZiplineCargo.separateOverlappingParked(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                float vol = ZiplineConfig.getEffectiveVolume(0.35f);
                if (vol > 0.001f) {
                    this.world.playSoundEffect(
                        null, SoundCategory.ENTITY_SOUNDS,
                        this.x, this.y, this.z,
                        "bta_zipline:zipline.wrench", vol, 1.35f
                    );
                }
                this.prevForwardInput = forwardInput;
                return;
            }
            if (!canStopHere && this.speed < 0.06) {
                this.speed = 0.06;
            }
        } else if (ZiplineConfig.realisticPhysics) {
            double sinTheta = -tangent[1];
            this.speed += sinTheta * ZiplineConfig.gravityAccel * (this.usingPulley ? 1.0 : 0.65);

            if (forwardInput > 0.1f) {
                this.speed += this.usingPulley ? 0.032 : 0.014;
                if (this.speed < effectiveMinSpeed) {
                    this.speed = Math.min(effectiveMinSpeed, this.speed + 0.05);
                }
            } else {
                double cruiseFloor = (this.usingPulley ? 0.24 : 0.16) * tensionMult;
                if (this.speed < cruiseFloor) {
                    this.speed = Math.min(cruiseFloor, this.speed + 0.02);
                }
            }

            this.speed *= this.usingPulley ? 0.992 : 0.978;
        } else {
            double target = effectiveMinSpeed + (effectiveMaxSpeed - effectiveMinSpeed)
                * (forwardInput > 0.1f ? 0.85 : 0.45);
            this.speed += (target - this.speed) * 0.18;
        }

        this.prevForwardInput = forwardInput;

        if (this.speed <= 0.0) {
            if (canStopHere) {
                this.speed = 0.0;
                this.stopped = true;
                syncDataToClient();
                EntityZiplineCargo.separateOverlappingParked(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                return;
            } else if (this.reverseCooldown <= 0) {
                reverseDirection(0.10);
                return;
            } else {
                this.speed = 0.06;
            }
        } else if (!canStopHere && this.speed < 0.06) {
            this.speed = 0.06;
        } else if (this.speed > effectiveMaxSpeed) {
            this.speed = effectiveMaxSpeed;
        }

        // Configurable accidental pulley slip / derailment (never affects Reinforced Pulley)
        if (ZiplineConfig.derailChance > 0 && this.usingPulley && !this.reinforced
                && this.warmUpTicks > 8 && this.progress > 0.08 && this.progress < 0.92) {
            double base = ZiplineConfig.derailChance == 1 ? 0.0005
                : (ZiplineConfig.derailChance == 2 ? 0.0016 : 0.0040);
            double risk = base * (0.7 + this.speed * 0.9 + Math.abs(tangent[1]) * 0.8);
            if (this.random.nextDouble() < risk) {
                derailRider(tangent);
                return;
            }
        }

        // Bare-hand friction burn
        if (!this.usingPulley && ZiplineConfig.handSlideDamage && this.passenger instanceof Player) {
            Player p = (Player) this.passenger;
            if (!p.gamemode.isPlayerInvulnerable() && this.speed > 0.22) {
                this.handBurnTicks++;
                if (this.handBurnTicks >= 30 && (this.handBurnTicks - 30) % 25 == 0) {
                    p.hurt(null, 1, DamageType.GENERIC);
                    if (ZiplineConfig.particlesEnabled) {
                        this.world.spawnParticle("smoke", this.x, this.y - 0.15, this.z, 0.0, 0.03, 0.0, 0);
                        this.world.spawnParticle("smoke", this.x + 0.05, this.y - 0.12, this.z - 0.05, 0.0, 0.03, 0.0, 0);
                    }
                }
            }
        }

        // Dynamic durability wear weighted by speed, uphill angle, and cable tension (visible & persisted across short rides!)
        if (this.usingPulley && !this.reinforced && ZiplineConfig.pulleyDurability && this.passenger instanceof Player) {
            Player p = (Player) this.passenger;
            if (p.gamemode.consumeBlocks() && this.speed > 0.02) {
                double speedStress = 1.0 + Math.max(0.0, (this.speed - 0.45) * 1.4);
                double slopeStress = (tangent[1] > 0.05) ? (1.0 + tangent[1] * 1.3) : 1.0;
                double tensionStress = 0.95 + this.tension * 0.06;
                this.durabilityAccum += this.speed * speedStress * slopeStress * tensionStress;

                while (this.durabilityAccum >= 6.0) {
                    this.durabilityAccum -= 6.0;
                    if (this.fromParkedCargo) {
                        this.parkedPulleyDamage++;
                        if (this.parkedPulleyDamage >= 256) {
                            this.usingPulley = false;
                            this.fromParkedCargo = false;
                            onPulleyBroken(p);
                            break;
                        }
                    } else if (this.attachedPulleyStack != null) {
                        int newDmg = this.attachedPulleyStack.getMetadata() + 1;
                        this.attachedPulleyStack.setMetadata(newDmg);
                        if (newDmg >= this.attachedPulleyStack.getMaxDamage()) {
                            this.attachedPulleyStack = null;
                            this.usingPulley = false;
                            onPulleyBroken(p);
                            break;
                        }
                    }
                }
            }
        }

        if (!this.stopped && !this.vacatedStartQueue && this.progress * this.totalLength > (this.doubleCarrier ? 2.4 : 1.8)) {
            this.vacatedStartQueue = true;
            EntityZiplineCargo.rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        }

        double nextProgress = this.progress + (this.speed / this.totalLength);
        if (nextProgress <= 0.0) {
            this.speed = 0.0;
            this.stopped = true;
            syncDataToClient();
            return;
        }
        if (ZiplineConfig.riderArrivalMode == 1 && !this.clearedQueueOverride && this.warmUpTicks > 4 && this.totalLength > 1.5) {
            double queueStopT = findDestinationQueueStopT();
            if (queueStopT > 0.0 && this.progress < queueStopT && nextProgress >= queueStopT) {
                this.progress = queueStopT;
                this.stopped = true;
                this.stoppedAtQueue = true;
                this.speed = 0.0;
                double[] holdPos = getCablePoint(this.progress);
                this.setPos(holdPos[0], holdPos[1], holdPos[2]);
                syncDataToClient();
                EntityZiplineCargo.separateOverlappingParked(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
                this.prevForwardInput = forwardInput;
                return;
            }
        }
        boolean secondHookLeads = this.doubleCarrier && (isCanonicalOrder() ? this.riderOnRear : !this.riderOnRear);
        double endClearance = this.doubleCarrier ? (secondHookLeads ? 1.55 : 1.05) : 0.85;
        double endStopT = Math.max(0.05, 1.0 - endClearance / Math.max(2.0, this.totalLength));
        if (ZiplineConfig.riderEndAction == 1) {
            if (!this.stoppedAtEnd && nextProgress >= endStopT) {
                this.progress = endStopT;
                this.stopped = true;
                this.stoppedAtEnd = true;
                this.speed = 0.0;
                double[] holdPos = getCablePoint(this.progress);
                this.setPos(holdPos[0], holdPos[1], holdPos[2]);
                syncDataToClient();
                EntityZiplineCargo.rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
                float vol = ZiplineConfig.getEffectiveVolume(0.35f);
                if (vol > 0.001f) {
                    this.world.playSoundEffect(
                        null, SoundCategory.ENTITY_SOUNDS,
                        this.x, this.y, this.z,
                        "bta_zipline:zipline.wrench", vol, 1.35f
                    );
                }
                this.prevForwardInput = forwardInput;
                return;
            }
        } else if (nextProgress >= 1.0) {
            arriveAtDestination();
            return;
        }

        double[] nextPos = getCablePoint(nextProgress);
        if (this.warmUpTicks > 4 && nextProgress > 0.12 && nextProgress < 0.88
                && isBlockedForRider(nextPos[0], nextPos[1], nextPos[2])) {
            if (ZiplineConfig.impactDamage && this.speed > 0.55 && this.passenger instanceof Player) {
                Player p = (Player) this.passenger;
                if (!p.gamemode.isPlayerInvulnerable()) {
                    int dmg = Math.max(1, (int) Math.round((this.speed - 0.45) * 6.0));
                    p.hurt(null, dmg, DamageType.FALL);
                }
            }
            dismountSafely(0.10, false);
            return;
        }

        this.progress = nextProgress;
        this.setPos(nextPos[0], nextPos[1], nextPos[2]);

        double[] nextTan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(nextTan[2], nextTan[0]) * 180.0 / Math.PI) - 90.0f;
        this.passenger.fallDistance = 0.0f;

        syncDataToClient();

        if (this.soundCooldown <= 0) {
            float speedNorm = (float) Math.min(1.0, this.speed / Math.max(0.3, ZiplineConfig.maxSpeed));
            float vol = ZiplineConfig.getEffectiveVolume(0.24f + 0.34f * speedNorm);
            if (vol > 0.001f) {
                float pitch = (float) Math.max(0.78, Math.min(1.50, 0.75 + this.speed * 0.68));
                this.world.playSoundEffect(
                    null, SoundCategory.ENTITY_SOUNDS,
                    this.x, this.y, this.z,
                    "bta_zipline:zipline.ride", vol, pitch
                );
            }
            this.soundCooldown = 5;
        } else {
            this.soundCooldown--;
        }

        if (ZiplineConfig.particlesEnabled && this.speed > 0.52 && (this.warmUpTicks % 2 == 0)) {
            this.world.spawnParticle("smoke", this.x, this.y + 0.05, this.z, 0.0, 0.02, 0.0, 0);
            if (this.speed > 0.78 && this.random.nextInt(3) == 0) {
                this.world.spawnParticle("flame", this.x, this.y + 0.04, this.z, 0.0, -0.01, 0.0, 0);
            }
        }
    }

    private void spawnCarriedLanternParticles() {
        if (!this.doubleCarrier || !this.carried3D || !ZiplineConfig.particlesEnabled
                || !EntityZiplineCargo.isFireflyLanternStack(this.carriedDisplayStack)
                || this.random.nextInt(7) != 0) {
            return;
        }
        String particle = EntityZiplineCargo.getFireflyParticleName(this.carriedDisplayStack);
        if (particle == null) {
            return;
        }
        double[] cTan = getCanonicalTangent();
        double horiz = Math.hypot(cTan[0], cTan[2]);
        double hxDir = horiz > 1.0e-5 ? cTan[0] / horiz : 0.0;
        double hzDir = horiz > 1.0e-5 ? cTan[2] / horiz : 1.0;
        double pitchRad = Math.toRadians(getCanonicalPitchDeg());
        double dirSign = this.riderOnRear ? 1.0 : -1.0;
        double zSpan = 0.34 * Math.cos(pitchRad);
        double carriageShiftY = dirSign * 0.34 * Math.sin(pitchRad);
        double minWheelY = -0.34 * Math.abs(Math.sin(pitchRad));
        double beamBotY = Math.min(-0.25, minWheelY - 0.10) - 0.06;
        double riderFrameOffsetY = carriageShiftY + (beamBotY + 0.31);
        double px = this.x + dirSign * 2.0 * zSpan * hxDir + (this.random.nextDouble() - 0.5) * 0.42;
        double py = this.y + riderFrameOffsetY - 0.66 + (this.random.nextDouble() - 0.5) * 0.34;
        double pz = this.z + dirSign * 2.0 * zSpan * hzDir + (this.random.nextDouble() - 0.5) * 0.42;
        this.world.spawnParticle(particle, px, py, pz, 0.0, 0.0, 0.0, 0);
    }

    private void onPulleyBroken(Player player) {
        this.durabilityAccum = 0.0;
        if (ZiplineConfig.particlesEnabled) {
            for (int i = 0; i < 4; i++) {
                this.world.spawnParticle("smoke", this.x, this.y + 0.05, this.z,
                    (this.random.nextDouble() - 0.5) * 0.06, 0.04, (this.random.nextDouble() - 0.5) * 0.06, 0);
            }
        }
        playDetachSound(0.55f);
        ZiplineChat.sendTranslated(player, "message.bta_zipline.pulley_broke");
        dropCarriedCargo(getCableTangent(this.progress));
        syncDataToClient();
    }

    private void derailRider(double[] tan) {
        Entity rider = this.passenger;
        if (rider != null) {
            this.passenger = null;
            rider.vehicle = null;
            moveRiderSafelyBelow(rider);
            rider.xd = tan[0] * this.speed * 0.95;
            rider.yd = Math.min(0.06, tan[1] * this.speed * 0.65);
            rider.zd = tan[2] * this.speed * 0.95;
            if (rider instanceof Player) {
                ZiplineChat.sendTranslated((Player) rider, "message.bta_zipline.derailed");
            }
        }

        if (this.fromParkedCargo && this.usingPulley) {
            this.fromParkedCargo = false;
            ItemStack drop = makePulleyStack(this.reinforced, this.doubleCarrier, this.parkedPulleyDamage);
            spawnDroppedPulley(drop, tan);
            dropCarriedCargo(tan);
        } else {
            returnBoundPulley(rider, ZiplineConfig.derailDropsPulley, tan);
            dropCarriedCargo(tan);
        }

        if (ZiplineConfig.particlesEnabled) {
            for (int i = 0; i < 5; i++) {
                this.world.spawnParticle("smoke", this.x, this.y + 0.05, this.z,
                    (this.random.nextDouble() - 0.5) * 0.08, 0.04, (this.random.nextDouble() - 0.5) * 0.08, 0);
            }
        }
        playDetachSound(0.65f);
        this.remove();
    }

    private void spawnDroppedPulley(ItemStack stack, double[] tan) {
        if (stack == null || stack.stackSize <= 0 || this.world.isClientSide) {
            return;
        }
        EntityItem item = new EntityItem(this.world, this.x, this.y - 0.25, this.z, stack);
        if (tan != null && tan.length >= 3) {
            item.xd = tan[0] * this.speed * 0.85;
            item.yd = tan[1] * this.speed * 0.5 + 0.08;
            item.zd = tan[2] * this.speed * 0.85;
        }
        item.pickupDelay = 10;
        this.world.entityJoinedWorld(item);
    }

    private void returnBoundPulley(Entity rider, boolean dropInWorld, double[] tan) {
        if (this.world.isClientSide || this.attachedPulleyStack == null) {
            return;
        }
        ItemStack stack = this.attachedPulleyStack;
        this.attachedPulleyStack = null;

        if (!this.reinforced && ZiplineConfig.pulleyDurability && this.durabilityAccum > 0.01) {
            CompoundTag tag = stack.getData();
            if (tag == null) {
                tag = new CompoundTag();
                stack.setData(tag);
            }
            tag.putDouble(TAG_WEAR_FRAC, this.durabilityAccum);
        }

        if (dropInWorld || !(rider instanceof Player) || rider.removed) {
            spawnDroppedPulley(stack, tan);
        } else {
            ZiplineOffhandHelper.restoreToOriginSlot((Player) rider, stack, this.pulleyFromOffhand, this.pulleyOriginSlot);
        }
    }

    private boolean areAnchorsValid() {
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
            TileEntity endTe = this.world.getTileEntity(endBX, endBY, endBZ);
            if (endTe instanceof TileEntityZiplineAnchor && !((TileEntityZiplineAnchor) endTe).hasLink(startBX, startBY, startBZ)) {
                return false;
            }
        }
        return true;
    }

    private double findDestinationQueueStopT() {
        List<EntityZiplineCargo> queue = EntityZiplineCargo.findParkedCargoAtEnd(
            this.world, endBX, endBY, endBZ, startBX, startBY, startBZ
        );
        if (queue.isEmpty()) {
            return -1.0;
        }
        double backEndT = 1.0;
        double myHalf = EntityZiplineCargo.halfWidthFor(this.carriedCargoType, this.doubleCarrier) / this.totalLength;
        for (EntityZiplineCargo c : queue) {
            double tRider = 1.0 - c.getProgress();
            double cHalf = EntityZiplineCargo.halfWidthFor(c) / this.totalLength;
            double stopT = tRider - cHalf - myHalf - 0.12 / this.totalLength;
            if (stopT < backEndT) {
                backEndT = stopT;
            }
        }
        return Math.max(0.05, Math.min(0.97, backEndT));
    }

    private void dropCarriedCargo(double[] tan) {
        if (this.world.isClientSide || this.carriedCargoType == 0) {
            return;
        }
        if (this.carriedDisplayStack != null && this.carriedDisplayStack.stackSize > 0) {
            spawnDroppedPulley(this.carriedDisplayStack.copy(), tan);
        }
        for (int i = 0; i < this.carriedChestItems.length; i++) {
            if (this.carriedChestItems[i] != null && this.carriedChestItems[i].stackSize > 0) {
                spawnDroppedPulley(this.carriedChestItems[i].copy(), tan);
                this.carriedChestItems[i] = null;
            }
        }
        this.carriedCargoType = 0;
        this.carriedDisplayStack = null;
    }

    private double getMidpointProgress() {
        if (!this.doubleCarrier || this.totalLength <= 1.0) {
            return this.progress;
        }
        double hookSignCanonical = this.riderOnRear ? -1.0 : 1.0;
        double hookSignTravel = isCanonicalOrder() ? hookSignCanonical : -hookSignCanonical;
        return Math.max(0.015, Math.min(0.985, this.progress - (hookSignTravel * 0.34 / Math.max(2.0, this.totalLength))));
    }

    private void returnParkedPulleyIfNeeded(boolean midCableDismount) {
        if (this.world.isClientSide || !this.fromParkedCargo || !this.usingPulley) {
            return;
        }
        this.fromParkedCargo = false;
        if (areAnchorsValid()) {
            double centerT = getMidpointProgress();
            if (midCableDismount) {
                boolean stayParked = (this.stopped || this.speed <= 0.05) && ZiplineConfig.stoppedRiderDismount == 1;
                if (stayParked) {
                    EntityZiplineCargo.parkRiderPulleyMidCable(
                        this.world, startBX, startBY, startBZ, endBX, endBY, endBZ,
                        slotA, slotB, tension, centerT,
                        this.reinforced, this.doubleCarrier, this.parkedPulleyDamage,
                        this.carriedCargoType, this.carriedDisplayStack, this.carriedChestItems, this.carriedOnRear, this.carried3D
                    );
                } else {
                    EntityZiplineCargo.releaseRiderPulley(
                        this.world, startBX, startBY, startBZ, endBX, endBY, endBZ,
                        slotA, slotB, tension, centerT, this.speed,
                        this.reinforced, this.doubleCarrier, this.parkedPulleyDamage,
                        this.carriedCargoType, this.carriedDisplayStack, this.carriedChestItems, this.carriedOnRear, this.carried3D
                    );
                }
            } else {
                // Rider reached destination anchor -> park pulley at front of destination queue cleanly!
                EntityZiplineCargo.spawnParkedAtFront(
                    this.world, endBX, endBY, endBZ, startBX, startBY, startBZ,
                    slotB, slotA, tension, this.reinforced, this.doubleCarrier, this.parkedPulleyDamage,
                    this.carriedCargoType, this.carriedDisplayStack, this.carriedChestItems, this.carriedOnRear,
                    this.carried3D, Math.max(0.015, 1.0 - centerT)
                );
            }
        } else {
            ItemStack drop = makePulleyStack(this.reinforced, this.doubleCarrier, this.parkedPulleyDamage);
            this.dropItem(drop, 0.05f);
            dropCarriedCargo(null);
        }
    }

    private boolean isBlockedForRider(double tx, double ty, double tz) {
        int bx = (int) Math.floor(tx);
        int bz = (int) Math.floor(tz);
        int headY = (int) Math.floor(ty - 0.42);
        int chestY = (int) Math.floor(ty - 1.05);
        return this.world.isBlockOpaqueCube(bx, headY, bz) || this.world.isBlockOpaqueCube(bx, chestY, bz);
    }

    private void arriveAtDestination() {
        Entity rider = this.passenger;
        double[] tan = getCableTangent(1.0);
        int endMeta = ZiplineMath.getAnchorMeta(this.world, endBX, endBY, endBZ);
        double[] landPt = ZiplineMath.attachPoint(this.world, endBX, endBY, endBZ, slotB);

        int bx = (int) Math.floor(landPt[0]);
        int bz = (int) Math.floor(landPt[2]);
        boolean aboveClear = !this.world.isBlockOpaqueCube(bx, endBY + 1, bz)
            && !this.world.isBlockOpaqueCube(bx, endBY + 2, bz);

        if (rider != null) {
            this.passenger = null;
            rider.vehicle = null;
            if (endMeta == ZiplineMath.META_FLOOR && aboveClear) {
                rider.moveTo(landPt[0], endBY + 0.90, landPt[2], rider.yRot, rider.xRot);
            } else if (endMeta >= ZiplineMath.META_WALL_NORTH && aboveClear) {
                rider.moveTo(landPt[0], endBY + 0.78, landPt[2], rider.yRot, rider.xRot);
            } else {
                moveRiderSafelyBelow(rider);
            }
            rider.xd = tan[0] * this.speed * 0.28;
            rider.yd = 0.12;
            rider.zd = tan[2] * this.speed * 0.28;
            rider.fallDistance = 0.0f;
        }

        this.remove();
        returnBoundPulley(rider, false, tan);
        returnParkedPulleyIfNeeded(false);
        playDetachSound(1.05f);
        reflowQueuesAfterStop(this.stopped);
    }

    private void dismountAtStartAnchor() {
        Entity rider = this.passenger;
        double[] tan = getCableTangent(0.0);
        int startMeta = ZiplineMath.getAnchorMeta(this.world, startBX, startBY, startBZ);
        double[] landPt = ZiplineMath.attachPoint(this.world, startBX, startBY, startBZ, slotA);

        int bx = (int) Math.floor(landPt[0]);
        int bz = (int) Math.floor(landPt[2]);
        boolean aboveClear = !this.world.isBlockOpaqueCube(bx, startBY + 1, bz)
            && !this.world.isBlockOpaqueCube(bx, startBY + 2, bz);

        if (rider != null) {
            this.passenger = null;
            rider.vehicle = null;
            if (startMeta == ZiplineMath.META_FLOOR && aboveClear) {
                rider.moveTo(landPt[0], startBY + 0.90, landPt[2], rider.yRot, rider.xRot);
            } else if (startMeta >= ZiplineMath.META_WALL_NORTH && aboveClear) {
                rider.moveTo(landPt[0], startBY + 0.78, landPt[2], rider.yRot, rider.xRot);
            } else {
                moveRiderSafelyBelow(rider);
            }
            rider.xd = 0.0;
            rider.yd = 0.08;
            rider.zd = 0.0;
            rider.fallDistance = 0.0f;
        }

        this.remove();
        returnBoundPulley(rider, false, tan);
        if (!this.world.isClientSide && this.fromParkedCargo && this.usingPulley) {
            this.fromParkedCargo = false;
            if (areAnchorsValid()) {
                EntityZiplineCargo.spawnParkedAtFront(
                    this.world, startBX, startBY, startBZ, endBX, endBY, endBZ,
                    slotA, slotB, tension, this.reinforced, this.doubleCarrier, this.parkedPulleyDamage,
                    this.carriedCargoType, this.carriedDisplayStack, this.carriedChestItems, this.carriedOnRear,
                    this.carried3D, getMidpointProgress()
                );
            } else {
                ItemStack drop = makePulleyStack(this.reinforced, this.doubleCarrier, this.parkedPulleyDamage);
                this.dropItem(drop, 0.05f);
                dropCarriedCargo(null);
            }
        }
        playDetachSound(0.95f);
        reflowQueuesAfterStop(this.stopped);
    }

    private void dismountSafely(double boostY, boolean launch) {
        Entity rider = this.passenger;
        double[] tan = getCableTangent(this.progress);
        if (rider != null) {
            this.passenger = null;
            rider.vehicle = null;
            moveRiderSafelyBelow(rider);
            double mult = launch ? 0.85 : 0.45;
            rider.xd = tan[0] * this.speed * mult;
            rider.yd = boostY;
            rider.zd = tan[2] * this.speed * mult;
            rider.fallDistance = 0.0f;
        }
        this.remove();
        returnBoundPulley(rider, false, tan);
        // stopped at the end of the cable, a parked-cargo pulley joins the front of that queue (as with Shift)
        returnParkedPulleyIfNeeded(!this.stoppedAtEnd);
        playDetachSound(0.95f);
        reflowQueuesAfterStop(this.stopped);
    }

    /**
     * A rider standing still on the cable has the queues laid out around them (a stopped rider is a barrier). When
     * they leave the cable, both queues close up again. Called after remove(), so this trolley no longer counts.
     */
    private void reflowQueuesAfterStop(boolean wasStopped) {
        if (!wasStopped || this.world == null || this.world.isClientSide) {
            return;
        }
        EntityZiplineCargo.rebalanceParkedSlots(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        EntityZiplineCargo.rebalanceParkedSlots(this.world, endBX, endBY, endBZ, startBX, startBY, startBZ);
    }

    private void moveRiderSafelyBelow(Entity entity) {
        double hangingFeetY = this.y - 2.20;
        double chosenFeetY = hangingFeetY;
        if (!isFreeAtFeet(this.x, chosenFeetY, this.z)) {
            if (isFreeAtFeet(this.x, this.y - 1.20, this.z)) {
                chosenFeetY = this.y - 1.20;
            } else if (isFreeAtFeet(this.x, this.y + 0.15, this.z)) {
                chosenFeetY = this.y + 0.15;
            }
        }
        entity.moveTo(this.x, chosenFeetY, this.z, entity.yRot, entity.xRot);
        entity.fallDistance = 0.0f;
    }

    private boolean isFreeAtFeet(double px, double feetY, double pz) {
        int bx = (int) Math.floor(px);
        int bz = (int) Math.floor(pz);
        int by0 = (int) Math.floor(feetY);
        int by1 = (int) Math.floor(feetY + 1.65);
        return !this.world.isBlockOpaqueCube(bx, by0, bz) && !this.world.isBlockOpaqueCube(bx, by1, bz);
    }

    @Override
    public void moveExitingEntity(Entity entity) {
        moveRiderSafelyBelow(entity);
    }

    @Override
    public Entity ejectRider() {
        Entity rider = this.passenger;
        if (rider == null) {
            return null;
        }
        double distToStart = this.progress * Math.max(1.0, this.totalLength);
        double distToEnd = (1.0 - this.progress) * Math.max(1.0, this.totalLength);
        if (this.stoppedAtEnd || distToEnd <= 2.6) {
            arriveAtDestination();
            return rider;
        }
        if (distToStart <= 2.6) {
            dismountAtStartAnchor();
            return rider;
        }
        double[] tan = getCableTangent(this.progress);
        this.passenger = null;
        rider.vehicle = null;
        moveExitingEntity(rider);
        rider.xd = tan[0] * this.speed * 0.4;
        rider.yd = 0.08;
        rider.zd = tan[2] * this.speed * 0.4;
        rider.fallDistance = 0.0f;
        returnBoundPulley(rider, false, tan);
        returnParkedPulleyIfNeeded(true);
        playDetachSound(0.95f);
        this.remove();
        reflowQueuesAfterStop(this.stopped);
        return rider;
    }

    private void playDetachSound(float pitch) {
        float vol = ZiplineConfig.getEffectiveVolume(0.7f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.detach", vol, pitch
            );
        }
    }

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
        tag.putDouble("Progress", progress);
        tag.putDouble("Speed", speed);
        tag.putBoolean("UsingPulley", usingPulley);
        tag.putBoolean("Reinforced", reinforced);
        tag.putBoolean("DoubleCarrier", doubleCarrier);
        tag.putBoolean("FromParkedCargo", fromParkedCargo);
        tag.putInt("ParkedPulleyDamage", parkedPulleyDamage);
        tag.putBoolean("PulleyFromOffhand", pulleyFromOffhand);
        tag.putInt("PulleyOriginSlot", pulleyOriginSlot);
        tag.putDouble("DurabilityAccum", durabilityAccum);
        tag.putBoolean("Stopped", stopped);
        tag.putBoolean("MountedIdle", mountedIdle);
        tag.putBoolean("StoppedAtEnd", stoppedAtEnd);
        tag.putBoolean("StoppedAtQueue", stoppedAtQueue);
        tag.putBoolean("ClearedQueueOverride", clearedQueueOverride);
        tag.putInt("CarriedCargoType", carriedCargoType);
        tag.putBoolean("CarriedOnRear", carriedOnRear);
        tag.putBoolean("RiderOnRear", riderOnRear);
        tag.putBoolean("Carried3D", carried3D);
        if (this.carriedDisplayStack != null) {
            CompoundTag cTag = new CompoundTag();
            this.carriedDisplayStack.writeToNBT(cTag);
            tag.put("CarriedDisplayItem", cTag);
        }
        ListTag carriedList = new ListTag();
        for (int i = 0; i < this.carriedChestItems.length; i++) {
            if (this.carriedChestItems[i] != null) {
                CompoundTag slotTag = new CompoundTag();
                slotTag.putByte("Slot", (byte) i);
                this.carriedChestItems[i].writeToNBT(slotTag);
                carriedList.addTag(slotTag);
            }
        }
        tag.put("CarriedChestItems", carriedList);
        if (this.attachedPulleyStack != null) {
            CompoundTag pTag = new CompoundTag();
            this.attachedPulleyStack.writeToNBT(pTag);
            tag.put("AttachedPulley", pTag);
        }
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
        this.progress = tag.getDouble("Progress");
        this.speed = tag.getDouble("Speed");
        if (tag.containsKey("UsingPulley")) {
            this.usingPulley = tag.getBoolean("UsingPulley");
        }
        this.reinforced = tag.containsKey("Reinforced") && tag.getBoolean("Reinforced");
        this.doubleCarrier = tag.containsKey("DoubleCarrier") && tag.getBoolean("DoubleCarrier");
        this.fromParkedCargo = tag.containsKey("FromParkedCargo") && tag.getBoolean("FromParkedCargo");
        this.parkedPulleyDamage = tag.containsKey("ParkedPulleyDamage") ? tag.getInteger("ParkedPulleyDamage") : 0;
        this.pulleyFromOffhand = tag.containsKey("PulleyFromOffhand") && tag.getBoolean("PulleyFromOffhand");
        this.pulleyOriginSlot = tag.containsKey("PulleyOriginSlot") ? tag.getInteger("PulleyOriginSlot") : -1;
        this.durabilityAccum = tag.containsKey("DurabilityAccum") ? tag.getDouble("DurabilityAccum") : 0.0;
        this.stopped = tag.containsKey("Stopped") && tag.getBoolean("Stopped");
        this.mountedIdle = tag.containsKey("MountedIdle") && tag.getBoolean("MountedIdle");
        this.stoppedAtEnd = tag.containsKey("StoppedAtEnd") && tag.getBoolean("StoppedAtEnd");
        this.stoppedAtQueue = tag.containsKey("StoppedAtQueue") && tag.getBoolean("StoppedAtQueue");
        this.clearedQueueOverride = tag.containsKey("ClearedQueueOverride") && tag.getBoolean("ClearedQueueOverride");
        this.carriedCargoType = tag.containsKey("CarriedCargoType") ? tag.getInteger("CarriedCargoType") : 0;
        this.carriedOnRear = tag.containsKey("CarriedOnRear") && tag.getBoolean("CarriedOnRear");
        this.riderOnRear = tag.containsKey("RiderOnRear") && tag.getBoolean("RiderOnRear");
        this.carried3D = tag.containsKey("Carried3D") && tag.getBoolean("Carried3D");
        this.syncedOriginSlot = (this.usingPulley && !this.fromParkedCargo) ? (this.pulleyFromOffhand ? -2 : this.pulleyOriginSlot) : -1;
        if (tag.containsKey("CarriedDisplayItem")) {
            this.carriedDisplayStack = ItemStack.readItemStackFromNbt(tag.getCompound("CarriedDisplayItem"));
        } else {
            this.carriedDisplayStack = null;
        }
        for (int i = 0; i < this.carriedChestItems.length; i++) {
            this.carriedChestItems[i] = null;
        }
        if (tag.containsKey("CarriedChestItems")) {
            ListTag carriedList = tag.getList("CarriedChestItems");
            for (int i = 0; i < carriedList.tagCount(); i++) {
                CompoundTag slotTag = (CompoundTag) carriedList.tagAt(i);
                int slot = slotTag.getByte("Slot") & 0xFF;
                if (slot < this.carriedChestItems.length) {
                    this.carriedChestItems[slot] = ItemStack.readItemStackFromNbt(slotTag);
                }
            }
        }
        if (tag.containsKey("AttachedPulley")) {
            this.attachedPulleyStack = ItemStack.readItemStackFromNbt(tag.getCompound("AttachedPulley"));
        } else {
            this.attachedPulleyStack = null;
        }
        recomputeLength();
        syncDataToClient();
    }
}
