package com.bta.zipline.entity;

import com.bta.zipline.ZiplineChat;
import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.ZiplineMath;
import com.bta.zipline.ZiplineMod;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import com.mojang.nbt.tags.CompoundTag;
import com.mojang.nbt.tags.ListTag;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogicChest;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.block.ItemBlock;
import net.minecraft.core.player.inventory.InventorySorter;
import net.minecraft.core.player.inventory.container.Container;
import net.minecraft.core.sound.SoundCategory;
import net.minecraft.core.util.helper.DamageType;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;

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
    private float cargoFacingYaw = 0.0f;
    private double progress;
    private double speed;
    private double totalLength = 1.0;

    private ItemStack displayStack;
    private final ItemStack[] chestItems = new ItemStack[27];

    private int dispatchArmTick = -100;
    private int anchorCheckCooldown = 0;
    private int soundCooldown = 0;

    public EntityZiplineCargo(World world) {
        super(world);
        this.noPhysics = true;
        this.setSize(0.75f, 1.05f);
        this.heightOffset = 0.95f;
        this.viewScale = 4.0;
    }

    public EntityZiplineCargo(World world,
                              int startBX, int startBY, int startBZ,
                              int endBX, int endBY, int endBZ,
                              int slotA, int slotB, int tension,
                              double initialProgress) {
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
        this.progress = Math.max(0.02, Math.min(0.98, initialProgress));
        this.state = STATE_PARKED;
        this.cargoType = CARGO_EMPTY;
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

    public float getCargoFacingYaw() {
        return this.cargoFacingYaw;
    }

    public ItemStack getDisplayStack() {
        return this.displayStack;
    }

    public double getCurrentSpeed() {
        return this.speed;
    }

    public static boolean parkNewPulley(World world, Player player,
                                        int ax, int ay, int az,
                                        int bx, int by, int bz,
                                        int slotA, int slotB, int tension) {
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

        List<EntityZiplineCargo> parkedAtStart = findParkedCargoAtEnd(world, ax, ay, az, bx, by, bz);
        if (parkedAtStart.size() >= ZiplineConfig.maxParkedCargo) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_full");
            return false;
        }

        double chosenProgress = pickFreeParkProgress(parkedAtStart, totalLen);
        if (chosenProgress < 0.0) {
            ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_full");
            return false;
        }

        EntityZiplineCargo cargo = new EntityZiplineCargo(
            world, ax, ay, az, bx, by, bz, slotA, slotB, tension, chosenProgress
        );
        world.entityJoinedWorld(cargo);

        float vol = ZiplineConfig.getEffectiveVolume(0.7f);
        if (vol > 0.001f) {
            world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                cargo.x, cargo.y, cargo.z,
                "bta_zipline:zipline.attach", vol, 1.05f
            );
        }
        ZiplineChat.sendFormatted(player, "message.bta_zipline.cargo_placed", parkedAtStart.size() + 1, ZiplineConfig.maxParkedCargo);
        return true;
    }

    private static List<EntityZiplineCargo> findParkedCargoAtEnd(World world,
                                                                   int ax, int ay, int az,
                                                                   int bx, int by, int bz) {
        List<EntityZiplineCargo> result = new ArrayList<>();
        double span = Math.max(8.0, ZiplineConfig.maxCableLength + 8.0);
        AABB box = AABB.getTemporaryBB(
            ax - span, Math.min(ay, by) - 16.0, az - span,
            ax + span, Math.max(ay, by) + 16.0, az + span
        );
        List<EntityZiplineCargo> nearby = world.getEntitiesWithinAABB(EntityZiplineCargo.class, box);
        for (EntityZiplineCargo c : nearby) {
            if (c == null || c.removed || c.state != STATE_PARKED) continue;
            if (c.startBX == ax && c.startBY == ay && c.startBZ == az
                    && c.endBX == bx && c.endBY == by && c.endBZ == bz
                    && c.progress < 0.5) {
                result.add(c);
            }
        }
        return result;
    }

    private static double pickFreeParkProgress(List<EntityZiplineCargo> parkedAtStart, double totalLen) {
        int maxSlots = Math.max(1, ZiplineConfig.maxParkedCargo);
        for (int slotIdx = 0; slotIdx < maxSlots; slotIdx++) {
            double distFromAnchor = 1.35 + slotIdx * 1.20;
            double candidateT = Math.min(0.44, distFromAnchor / Math.max(1.0, totalLen));
            boolean occupied = false;
            for (EntityZiplineCargo existing : parkedAtStart) {
                if (Math.abs(existing.progress - candidateT) * totalLen < 0.85) {
                    occupied = true;
                    break;
                }
            }
            if (!occupied) {
                return candidateT;
            }
        }
        return -1.0;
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
            | ((this.tension & 0x3) << 10);
        this.entityData.set(DATA_FLAGS, flags);
        this.entityData.set(DATA_FACING, Math.round(this.cargoFacingYaw * 10.0f));
        this.entityData.set(DATA_DISPLAY_ITEM, this.displayStack != null ? this.displayStack.copy() : null);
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
        this.cargoFacingYaw = this.entityData.getInt(DATA_FACING) / 10.0f;
        this.displayStack = this.entityData.getItemStack(DATA_DISPLAY_ITEM);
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
            dropAllContents();
            float vol = ZiplineConfig.getEffectiveVolume(0.7f);
            if (vol > 0.001f) {
                this.world.playSoundEffect(
                    null, SoundCategory.ENTITY_SOUNDS,
                    this.x, this.y, this.z,
                    "bta_zipline:zipline.detach", vol, 0.9f
                );
            }
            this.remove();
            return true;
        }
        return false;
    }

    @Override
    public boolean interact(Player player) {
        if (player == null || this.removed) {
            return false;
        }
        if (this.world.isClientSide) {
            return true;
        }
        if (this.state == STATE_MOVING) {
            return true;
        }

        // Refresh tension & slots from anchor in case wrench was used while cargo was parked
        refreshLinkMetadata();

        if (player.isSneaking()) {
            if (this.tickCount - this.dispatchArmTick <= 15) {
                this.dispatchArmTick = -100;
                this.state = STATE_MOVING;
                this.speed = 0.06;
                syncDataToClient();
                float vol = ZiplineConfig.getEffectiveVolume(0.75f);
                if (vol > 0.001f) {
                    this.world.playSoundEffect(
                        null, SoundCategory.ENTITY_SOUNDS,
                        this.x, this.y, this.z,
                        "bta_zipline:zipline.attach", vol, 1.25f
                    );
                }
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

        if (this.cargoType == CARGO_CHEST) {
            player.displayChestScreen(this, this.x, this.y, this.z);
            return true;
        }

        if (this.cargoType == CARGO_ITEM) {
            ItemStack returned = this.displayStack != null ? this.displayStack.copy() : null;
            this.cargoType = CARGO_EMPTY;
            this.displayStack = null;
            syncDataToClient();
            if (returned != null) {
                player.inventory.insertItem(returned, false);
                if (returned.stackSize > 0) {
                    this.dropItem(returned, 0.1f);
                }
            }
            float vol = ZiplineConfig.getEffectiveVolume(0.6f);
            if (vol > 0.001f) {
                this.world.playSoundEffect(
                    null, SoundCategory.ENTITY_SOUNDS,
                    this.x, this.y, this.z,
                    "bta_zipline:zipline.detach", vol, 1.1f
                );
            }
            return true;
        }

        // CARGO_EMPTY + item in hand -> load onto the outermost empty parked slot on this end!
        ItemStack held = player.getHeldItem();
        if (held == null || held.stackSize <= 0) {
            return false;
        }

        EntityZiplineCargo target = pickOutermostEmptySlot();
        target.refreshLinkMetadata();
        float facing = computeFacingYaw(player, target);

        if (held.getItem() instanceof ItemBlock<?>) {
            Block<?> block = ((ItemBlock<?>) held.getItem()).getBlock();
            if (block != null && block.getLogic() instanceof BlockLogicChest) {
                ItemStack oneChest = held.copy();
                oneChest.stackSize = 1;
                target.cargoType = CARGO_CHEST;
                target.displayStack = oneChest;
                target.cargoFacingYaw = facing;
                target.syncDataToClient();
                if (player.gamemode.consumeBlocks()) {
                    held.consumeItem(player);
                }
                playAttachEffect(target, 0.95f);
                ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_chest_attached");
                return true;
            }
        }

        target.cargoType = CARGO_ITEM;
        target.displayStack = held.copy();
        target.cargoFacingYaw = facing;
        target.syncDataToClient();
        if (player.gamemode.consumeBlocks()) {
            player.inventory.setItem(player.inventory.getCurrentItemIndex(), null);
        }
        playAttachEffect(target, 1.15f);
        ZiplineChat.sendTranslated(player, "message.bta_zipline.cargo_item_attached");
        return true;
    }

    private EntityZiplineCargo pickOutermostEmptySlot() {
        List<EntityZiplineCargo> parked = findParkedCargoAtEnd(this.world, startBX, startBY, startBZ, endBX, endBY, endBZ);
        EntityZiplineCargo best = this;
        double bestProgress = this.cargoType == CARGO_EMPTY ? this.progress : -1.0;
        for (EntityZiplineCargo c : parked) {
            if (c.cargoType == CARGO_EMPTY && c.progress > bestProgress) {
                bestProgress = c.progress;
                best = c;
            }
        }
        return best;
    }

    private static float computeFacingYaw(Player player, EntityZiplineCargo target) {
        double dx = player.x - target.x;
        double dz = player.z - target.z;
        float raw = (float) (Math.atan2(dz, dx) * 180.0 / Math.PI) - 90.0f;
        return Math.round(raw / 45.0f) * 45.0f;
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

    private double computeCargoWeight() {
        if (this.cargoType == CARGO_EMPTY) {
            return 0.0;
        }
        if (this.cargoType == CARGO_ITEM) {
            int count = this.displayStack != null ? Math.max(1, this.displayStack.stackSize) : 1;
            return 0.15 + 0.25 * (Math.min(64, count) / 64.0);
        }
        int filledSlots = 0;
        for (ItemStack s : this.chestItems) {
            if (s != null && s.stackSize > 0) {
                filledSlots++;
            }
        }
        return 0.28 + 0.72 * (filledSlots / 27.0);
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.yRotO = this.yRot;
        this.xRotO = this.xRot;
        this.tickCount++;

        if (this.world.isClientSide) {
            readFromSynchedData();
            recomputeLength();
            double[] pos = getCablePoint(this.progress);
            this.setPos(pos[0], pos[1], pos[2]);
            if (this.totalLength > 1.0 && this.progress < 0.999) {
                double[] tan = getCableTangent(this.progress);
                this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;
            }
            return;
        }

        this.anchorCheckCooldown--;
        if (this.anchorCheckCooldown <= 0) {
            this.anchorCheckCooldown = 10;
            if (!anchorsAndLinkValid()) {
                dropAllContents();
                this.remove();
                return;
            }
        }

        if (this.state != STATE_MOVING) {
            return;
        }

        recomputeLength();
        double[] tan = getCableTangent(this.progress);
        double sinTheta = -tan[1]; // >0 downhill, <0 uphill
        double weight = computeCargoWeight();
        double tensionSpeed = ZiplineMath.getSpeedMultiplier(this.tension);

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

        double distRemaining = (1.0 - this.progress) * this.totalLength;
        double arriveClearance = 1.35;
        if (distRemaining < arriveClearance + 2.2) {
            this.speed = Math.max(0.08, Math.min(this.speed, 0.18 + (distRemaining - arriveClearance) * 0.12));
        }

        if (this.speed < 0.06) {
            this.speed = 0.06;
        } else if (this.speed > maxCargoSpeed) {
            this.speed = maxCargoSpeed;
        }

        double arriveProgress = Math.max(0.55, 1.0 - arriveClearance / Math.max(2.5, this.totalLength));
        double nextProgress = this.progress + (this.speed / Math.max(1.0, this.totalLength));

        if (nextProgress >= arriveProgress) {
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
        }
        return true;
    }

    private void parkAtDestination() {
        // Flip direction so next dispatch returns along the same cable!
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
        List<EntityZiplineCargo> parkedAtDest = findParkedCargoAtEnd(
            this.world, startBX, startBY, startBZ, endBX, endBY, endBZ
        );
        double freeT = pickFreeParkProgress(parkedAtDest, this.totalLength);
        if (freeT < 0.0) {
            // Stack neatly just past the last parked trolley at arrival
            parkedAtDest.sort(Comparator.comparingDouble(c -> c.progress));
            double lastT = parkedAtDest.isEmpty() ? 0.08 : parkedAtDest.get(parkedAtDest.size() - 1).progress;
            freeT = Math.min(0.46, lastT + 1.05 / Math.max(1.0, this.totalLength));
        }

        this.state = STATE_PARKED;
        this.speed = 0.0;
        this.progress = freeT;
        double[] pos = getCablePoint(this.progress);
        this.setPos(pos[0], pos[1], pos[2]);
        double[] tan = getCableTangent(this.progress);
        this.yRot = (float) (Math.atan2(tan[2], tan[0]) * 180.0 / Math.PI) - 90.0f;

        syncDataToClient();

        float vol = ZiplineConfig.getEffectiveVolume(0.65f);
        if (vol > 0.001f) {
            this.world.playSoundEffect(
                null, SoundCategory.ENTITY_SOUNDS,
                this.x, this.y, this.z,
                "bta_zipline:zipline.detach", vol, 1.0f
            );
        }
    }

    private void dropAllContents() {
        if (this.world.isClientSide) {
            return;
        }
        this.dropItem(new ItemStack(ZiplineMod.ZIPLINE_PULLEY, 1), 0.05f);
        if (this.cargoType == CARGO_CHEST) {
            if (this.displayStack != null) {
                this.dropItem(this.displayStack.copy(), 0.05f);
            }
            for (int i = 0; i < this.chestItems.length; i++) {
                if (this.chestItems[i] != null && this.chestItems[i].stackSize > 0) {
                    this.dropItem(this.chestItems[i].copy(), 0.05f);
                    this.chestItems[i] = null;
                }
            }
        } else if (this.cargoType == CARGO_ITEM && this.displayStack != null) {
            this.dropItem(this.displayStack.copy(), 0.05f);
        }
        this.cargoType = CARGO_EMPTY;
        this.displayStack = null;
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
        tag.putFloat("CargoYaw", cargoFacingYaw);
        tag.putDouble("Progress", progress);
        tag.putDouble("Speed", speed);

        if (this.displayStack != null) {
            CompoundTag itemTag = new CompoundTag();
            this.displayStack.writeToNBT(itemTag);
            tag.put("DisplayItem", itemTag);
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
        this.cargoFacingYaw = tag.getFloat("CargoYaw");
        this.progress = tag.getDouble("Progress");
        this.speed = tag.getDouble("Speed");

        if (tag.containsKey("DisplayItem")) {
            this.displayStack = ItemStack.readItemStackFromNbt(tag.getCompound("DisplayItem"));
        } else {
            this.displayStack = null;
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

        recomputeLength();
        syncDataToClient();
    }
}
