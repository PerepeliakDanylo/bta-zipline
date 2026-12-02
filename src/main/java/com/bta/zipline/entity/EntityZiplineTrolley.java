package com.bta.zipline.entity;

import com.bta.zipline.ZiplineClientInput;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.mojang.nbt.tags.CompoundTag;
import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.World;

public class EntityZiplineTrolley extends Entity {
    private static final int DATA_START_X = 16;
    private static final int DATA_START_Y = 17;
    private static final int DATA_START_Z = 18;
    private static final int DATA_END_X = 19;
    private static final int DATA_END_Y = 20;
    private static final int DATA_END_Z = 21;
    private static final int DATA_PROGRESS = 22;
    private static final int DATA_SPEED = 23;
    private static final int DATA_FLAGS = 24;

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
    private boolean fromParkedCargo = false;
    private int parkedPulleyDamage = 0;
    private boolean stopped = false;

    private int warmUpTicks;
    private int soundCooldown;
    private int handBurnTicks;
    private int reverseCooldown;
    private float prevForwardInput;
    private double durabilityAccum;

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
        this(world, startBX, startBY, startBZ, endBX, endBY, endBZ, slotA, slotB, tension, initialProgress, initialSpeed, usingPulley, false, false, 0);
    }

    public EntityZiplineTrolley(World world,
                                int startBX, int startBY, int startBZ,
                                int endBX, int endBY, int endBZ,
                                int slotA, int slotB, int tension,
                                double initialProgress, double initialSpeed,
                                boolean usingPulley, boolean reinforced,
                                boolean fromParkedCargo, int parkedPulleyDamage) {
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
        this.fromParkedCargo = usingPulley && fromParkedCargo;
        this.parkedPulleyDamage = this.reinforced ? 0 : Math.max(0, parkedPulleyDamage);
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

    public boolean isUsingPulley() {
        return this.usingPulley;
    }

    public boolean isReinforced() {
        return this.reinforced;
    }

    public boolean isStopped() {
        return this.stopped;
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
            | ((this.stopped ? 1 : 0) << 10);
        this.entityData.set(DATA_FLAGS, flags);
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
        // Riders never take fall damage while attached to a zipline trolley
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
        double riderY = (this.passenger instanceof Player)
            ? (this.y - 0.58)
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
            if (this.totalLength > 1.0 && this.progress < 0.999) {
                double[] tan = getCableTangent(this.progress);
                this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
            }
            return;
        }

        if (this.passenger == null || this.passenger.removed) {
            returnParkedPulleyIfNeeded(true);
            this.remove();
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

        if (totalLength <= 1.0) {
            recomputeLength();
        }

        double[] tangent = getCableTangent(this.progress);

        float forwardInput = 0.0f;
        boolean jumpPressed = false;
        double lookDot = 1.0;
        if (this.passenger instanceof Player
                && FabricLoader.getInstance().getEnvironmentType() == EnvType.CLIENT) {
            Player p = (Player) this.passenger;
            forwardInput = ZiplineClientInput.getForward(p);
            jumpPressed = ZiplineClientInput.isJumping(p);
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

        boolean canStopHere = canStopAtSlope(tangent[1]);
        boolean freshBackPress = forwardInput < -0.1f && this.prevForwardInput >= -0.1f;

        if (this.stopped) {
            // Re-check stop mode dynamically every tick in case the user changed Options mid-hang!
            if (!canStopHere) {
                this.stopped = false;
                if (ZiplineConfig.stopMode == 1 && tangent[1] > 0.30 && this.reverseCooldown <= 0) {
                    reverseDirection(0.10);
                    this.prevForwardInput = forwardInput;
                    return;
                }
                this.speed = 0.08;
            } else if (forwardInput > 0.1f) {
                if (lookDot < -0.35 && this.reverseCooldown <= 0) {
                    reverseDirection(Math.max(0.14, effectiveMinSpeed * 0.65));
                    this.prevForwardInput = forwardInput;
                    return;
                }
                this.stopped = false;
                this.speed = Math.max(0.12, effectiveMinSpeed * 0.55);
            } else if (freshBackPress && this.reverseCooldown <= 0) {
                reverseDirection(Math.max(0.14, effectiveMinSpeed * 0.65));
                this.prevForwardInput = forwardInput;
                return;
            } else {
                this.speed = 0.0;
                this.passenger.fallDistance = 0.0f;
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
        } else if (forwardInput < -0.1f) {
            this.speed = this.speed * 0.80 - 0.015;
            if (canStopHere && this.speed <= 0.045) {
                this.stopped = true;
                this.speed = 0.0;
                this.passenger.fallDistance = 0.0f;
                syncDataToClient();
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

        if (!canStopHere && this.speed < 0.06) {
            this.speed = 0.06;
        } else if (this.speed > effectiveMaxSpeed) {
            this.speed = effectiveMaxSpeed;
        }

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

        this.durabilityAccum += this.speed;
        if (this.usingPulley && !this.reinforced && ZiplineConfig.pulleyDurability && this.passenger instanceof Player) {
            Player p = (Player) this.passenger;
            if (p.gamemode.consumeBlocks() && this.durabilityAccum >= 40.0) {
                this.durabilityAccum -= 40.0;
                if (this.fromParkedCargo) {
                    this.parkedPulleyDamage++;
                    if (this.parkedPulleyDamage >= 256) {
                        this.usingPulley = false;
                        this.fromParkedCargo = false;
                    }
                } else {
                    ItemStack held = p.getHeldItem();
                    if (held != null && held.getItem() == ZiplineMod.ZIPLINE_PULLEY) {
                        held.damageItem(1, p);
                        if (held.stackSize <= 0) {
                            this.usingPulley = false;
                        }
                    }
                }
            }
        }

        double nextProgress = this.progress + (this.speed / this.totalLength);
        if (nextProgress >= 1.0) {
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
        }
        return true;
    }

    private void returnParkedPulleyIfNeeded(boolean coastToEnd) {
        if (this.world.isClientSide || !this.fromParkedCargo || !this.usingPulley) {
            return;
        }
        this.fromParkedCargo = false;
        if (areAnchorsValid()) {
            if (coastToEnd) {
                EntityZiplineCargo.spawnReturningPulley(
                    this.world, startBX, startBY, startBZ, endBX, endBY, endBZ,
                    slotA, slotB, tension, this.progress, this.speed,
                    this.reinforced, this.parkedPulleyDamage
                );
            } else {
                EntityZiplineCargo.spawnParkedArrivalPulley(
                    this.world, endBX, endBY, endBZ, startBX, startBY, startBZ,
                    slotB, slotA, tension, this.reinforced, this.parkedPulleyDamage
                );
            }
        } else {
            ItemStack drop = this.reinforced
                ? new ItemStack(ZiplineMod.ZIPLINE_PULLEY_REINFORCED, 1)
                : new ItemStack(ZiplineMod.ZIPLINE_PULLEY, 1, this.parkedPulleyDamage);
            this.dropItem(drop, 0.05f);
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

        returnParkedPulleyIfNeeded(false);
        playDetachSound(1.05f);
        this.remove();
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
        returnParkedPulleyIfNeeded(true);
        playDetachSound(0.95f);
        this.remove();
    }

    private void moveRiderSafelyBelow(Entity entity) {
        double hangingFeetY = this.y - 0.58 - entity.heightOffset;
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
        double[] tan = getCableTangent(this.progress);
        this.passenger = null;
        rider.vehicle = null;
        moveExitingEntity(rider);
        rider.xd = tan[0] * this.speed * 0.4;
        rider.yd = 0.08;
        rider.zd = tan[2] * this.speed * 0.4;
        rider.fallDistance = 0.0f;
        returnParkedPulleyIfNeeded(true);
        playDetachSound(0.95f);
        this.remove();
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
        tag.putBoolean("FromParkedCargo", fromParkedCargo);
        tag.putInt("ParkedPulleyDamage", parkedPulleyDamage);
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
        this.fromParkedCargo = tag.containsKey("FromParkedCargo") && tag.getBoolean("FromParkedCargo");
        this.parkedPulleyDamage = tag.containsKey("ParkedPulleyDamage") ? tag.getInteger("ParkedPulleyDamage") : 0;
        recomputeLength();
        syncDataToClient();
        if (this.passenger == null) {
            this.remove();
        }
    }
}
