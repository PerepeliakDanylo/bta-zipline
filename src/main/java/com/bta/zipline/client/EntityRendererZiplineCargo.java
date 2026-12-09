package com.bta.zipline.client;

import com.bta.zipline.ZiplineMod;
import com.bta.zipline.entity.EntityZiplineCargo;
import com.bta.zipline.item.ItemCargoBundle;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.Lighting;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.RenderBlocks;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelChest;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.block.model.BlockModelLayer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.item.model.ItemModelStandard;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.BlockLogic;
import net.minecraft.core.block.BlockLogicAlgae;
import net.minecraft.core.block.BlockLogicBrazier;
import net.minecraft.core.block.BlockLogicCandle;
import net.minecraft.core.block.BlockLogicChest;
import net.minecraft.core.block.BlockLogicCobweb;
import net.minecraft.core.block.BlockLogicFence;
import net.minecraft.core.block.BlockLogicFenceGate;
import net.minecraft.core.block.BlockLogicFenceThin;
import net.minecraft.core.block.BlockLogicFlower;
import net.minecraft.core.block.BlockLogicLadder;
import net.minecraft.core.block.BlockLogicLever;
import net.minecraft.core.block.BlockLogicRail;
import net.minecraft.core.block.BlockLogicSlab;
import net.minecraft.core.block.BlockLogicSlabPainted;
import net.minecraft.core.block.BlockLogicSpikes;
import net.minecraft.core.block.BlockLogicStairs;
import net.minecraft.core.block.BlockLogicTorch;
import net.minecraft.core.block.BlockLogicTrapDoor;
import net.minecraft.core.block.entity.TileEntity;
import net.minecraft.core.block.material.Material;
import net.minecraft.core.entity.Entity;
import net.minecraft.core.enums.LightLayer;
import net.minecraft.core.item.IArmorItem;
import net.minecraft.core.item.Item;
import net.minecraft.core.item.ItemBow;
import net.minecraft.core.item.ItemFireStriker;
import net.minecraft.core.item.ItemFishingRod;
import net.minecraft.core.item.ItemPlaceable;
import net.minecraft.core.item.ItemStack;
import net.minecraft.core.item.Items;
import net.minecraft.core.item.block.ItemBlock;
import net.minecraft.core.item.tool.ItemTool;
import net.minecraft.core.item.tool.ItemToolShears;
import net.minecraft.core.item.tool.ItemToolSword;
import net.minecraft.core.util.helper.Direction;
import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.util.phys.Vec3;
import net.minecraft.core.world.WorldSource;
import net.minecraft.core.world.biome.Biome;
import net.minecraft.core.world.season.SeasonManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Random;

@Environment(EnvType.CLIENT)
public class EntityRendererZiplineCargo extends EntityRenderer<EntityZiplineCargo> {
    private static final RenderBlocks SHARED_RENDER_BLOCKS = new RenderBlocks();
    private static final Random SHARED_RANDOM = new Random();
    private static final Map<BlockModel<?>, Double> DRAGONFLY_MAX_Y_CACHE = new IdentityHashMap<>();
    private static final WorldSource LANTERN_WORLD_SOURCE = new WorldSource() {
        @Override public int getBlockId(int x, int y, int z) { return 0; }
        @Override public Block<?> getBlock(int x, int y, int z) { return null; }
        @Override public TileEntity getTileEntity(int x, int y, int z) { return null; }
        @Override public float getBrightness(int x, int y, int z, int min) { return 1.0f; }
        @Override public int getLightmapCoord(int x, int y, int z, int min) { return LightmapHelper.getLightmapCoord(15, 15); }
        @Override public int getLightmapCoord(int block, int sky) { return LightmapHelper.getLightmapCoord(15, 15); }
        @Override public float getLightBrightness(int x, int y, int z) { return 1.0f; }
        @Override public int getBlockMetadata(int x, int y, int z) { return 0; }
        @Override public Material getBlockMaterial(int x, int y, int z) { return Material.glass; }
        @Override public boolean isBlockOpaqueCube(int x, int y, int z) { return false; }
        @Override public boolean isBlockNormalCube(int x, int y, int z) { return false; }
        @Override public double getBlockTemperature(int x, int z) { return 0.5; }
        @Override public double getBlockHumidity(int x, int z) { return 0.5; }
        @Override public SeasonManager getSeasonManager() { return null; }
        @Override public Biome getBlockBiome(int x, int y, int z) { return null; }
        @Override public int getSavedLightValue(LightLayer layer, int x, int y, int z) { return 15; }
        @Override public boolean isRetro() { return false; }
    };

    public EntityRendererZiplineCargo() {
        this.shadowSize = 0.0f;
    }

    @Override
    public void render(Tessellator tessellator, EntityZiplineCargo entity,
                       double x, double y, double z, float yaw, float partialTick) {
        if (entity == null) {
            return;
        }

        float canonicalYaw = entity.getCanonicalYawDeg();
        float pitchDeg = entity.getCanonicalPitchDeg();
        float sidestep = entity.getSidestep(partialTick);

        boolean lightmapEnabled = LightmapHelper.isLightmapEnabled();
        int entityLm = (entity.world != null) ? entity.getLightmapCoord(partialTick) : LightmapHelper.getLightmapCoord(15, 15);
        float light = 1.0f;
        if (!lightmapEnabled && entity.world != null) {
            light = Math.max(0.22f, entity.world.getLightBrightness(
                (int) Math.floor(entity.x),
                (int) Math.floor(entity.y),
                (int) Math.floor(entity.z)
            ));
        }

        boolean isDouble = entity.isDoubleCarrier();
        boolean reinforced = entity.isReinforced();
        int cargoType1 = entity.getCargoType();
        ItemStack stack1 = entity.getDisplayStack();
        boolean cargo3D1 = entity.isCargo3D();
        int cargoType2 = entity.getCargoType2();
        ItemStack stack2 = entity.getDisplayStack2();
        boolean cargo3D2 = entity.isCargo3D2();
        boolean mergedDoubleChest = entity.isMergedDoubleChest();
        double zSpan = 0.0;
        double doubleCargoShiftY = 0.0;
        if (isDouble) {
            double pitchRad = Math.toRadians(pitchDeg);
            zSpan = 0.34 * Math.cos(pitchRad);
            doubleCargoShiftY = PulleyVisualHelper.getDoubleBeamBotY(pitchDeg) + 0.31;
        }

        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);

        // 1A. Upper wheel carriage stays strictly aligned along the canonical wire & pitched with cable slope
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glRotatef(-canonicalYaw, 0.0f, 1.0f, 0.0f);
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entityLm);
        }
        PulleyVisualHelper.drawCarriage(tessellator, reinforced, isDouble, pitchDeg, light, false, false);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glPopAttrib();
        GL11.glPopMatrix();

        // 1B. Hinged pendulum matrix: stem(s), crossbar(s), clamp/peg, and cargo swing around the pitched wire
        GL11.glPushMatrix();
        if (Math.abs(sidestep) > 0.001f) {
            GL11.glRotatef(-canonicalYaw, 0.0f, 1.0f, 0.0f);
            GL11.glRotatef(-pitchDeg, 1.0f, 0.0f, 0.0f);
            GL11.glTranslated(0.0, -0.04, 0.0);
            GL11.glRotatef(sidestep * 64.0f, 0.0f, 0.0f, 1.0f);
            GL11.glTranslated(0.0, 0.04, 0.0);
            GL11.glRotatef(pitchDeg, 1.0f, 0.0f, 0.0f);
            GL11.glRotatef(canonicalYaw, 0.0f, 1.0f, 0.0f);
        }

        // Draw lower swivel yokes + hook clamps/pegs in canonicalYaw space
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glRotatef(-canonicalYaw, 0.0f, 1.0f, 0.0f);
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entityLm);
        }

        float stemR = reinforced ? 0.28f * light : 0.44f * light;
        float stemG = reinforced ? 0.31f * light : 0.48f * light;
        float stemB = reinforced ? 0.36f * light : 0.54f * light;
        float barR = reinforced ? 0.88f * light : 0.56f * light;
        float barG = reinforced ? 0.70f * light : 0.38f * light;
        float barB = reinforced ? 0.22f * light : 0.22f * light;

        tessellator.startDrawingQuads();
        if (isDouble) {
            PulleyVisualHelper.drawDoublePulleyLowerFrame(tessellator, reinforced, pitchDeg, light, true, true);
            drawHookOrClamp(tessellator, entity, cargoType1, stack1, cargo3D1, zSpan, doubleCargoShiftY, light, reinforced);
            drawHookOrClamp(tessellator, entity, cargoType2, stack2, cargo3D2, -zSpan, doubleCargoShiftY, light, reinforced);
        } else {
            PulleyVisualHelper.drawBox(tessellator, -0.032, -0.31, -0.032, 0.032, -0.04, 0.032, stemR, stemG, stemB);
            if (reinforced) {
                PulleyVisualHelper.drawBox(tessellator, -0.052, -0.095, -0.052, 0.052, -0.045, 0.052, barR, barG, barB);
            }
            PulleyVisualHelper.drawBox(tessellator, -0.15, -0.36, -0.04, 0.15, -0.305, 0.04, barR, barG, barB);
            drawHookOrClamp(tessellator, entity, cargoType1, stack1, cargo3D1, 0.0, 0.0, light, reinforced);
        }
        tessellator.draw();
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glPopAttrib();
        GL11.glPopMatrix();

        // Render attached cargo items / chests / merged 2-wide double chest
        if (isDouble && mergedDoubleChest && stack1 != null) {
            float chestYaw = entity.getCargoFacingYaw();
            GL11.glPushMatrix();
            GL11.glTranslated(0.0, doubleCargoShiftY, 0.0);
            renderMergedDoubleChest(tessellator, entity, stack1, chestYaw, light, lightmapEnabled, entityLm, partialTick);
            GL11.glPopMatrix();
        } else if (isDouble) {
            if (cargoType1 != EntityZiplineCargo.CARGO_EMPTY && stack1 != null) {
                float yaw1 = entity.getCargoFacingYaw();
                renderSlotWithLocalOffset(tessellator, SHARED_RENDER_BLOCKS, entity, cargoType1, stack1, cargo3D1, yaw1, zSpan, doubleCargoShiftY, canonicalYaw, light, lightmapEnabled, entityLm, partialTick);
            }
            if (cargoType2 != EntityZiplineCargo.CARGO_EMPTY && stack2 != null) {
                float yaw2 = entity.getCargoFacingYaw2();
                renderSlotWithLocalOffset(tessellator, SHARED_RENDER_BLOCKS, entity, cargoType2, stack2, cargo3D2, yaw2, -zSpan, doubleCargoShiftY, canonicalYaw, light, lightmapEnabled, entityLm, partialTick);
            }
        } else if (cargoType1 != EntityZiplineCargo.CARGO_EMPTY && stack1 != null) {
            float yaw1 = entity.getCargoFacingYaw();
            renderSlotWithLocalOffset(tessellator, SHARED_RENDER_BLOCKS, entity, cargoType1, stack1, cargo3D1, yaw1, 0.0, 0.0, canonicalYaw, light, lightmapEnabled, entityLm, partialTick);
        }

        if (lightmapEnabled && entity.world != null) {
            LightmapHelper.setLightmapCoord(entity.world.getLightmapCoord(
                (int) Math.floor(entity.x),
                (int) Math.floor(entity.y),
                (int) Math.floor(entity.z),
                0
            ));
        }

        GL11.glPopMatrix(); // Pendulum matrix
        GL11.glPopMatrix(); // Entity matrix
    }

    public static void renderCarriedSlot(Tessellator tessellator, RenderBlocks renderBlocks,
                                       Entity ownerEntity, int cargoType, ItemStack stack,
                                       boolean cargo3D, boolean reinforced,
                                       double localZ, float cableYaw, float light,
                                       boolean lightmapEnabled, int entityLm, float partialTick) {
        if (cargoType == EntityZiplineCargo.CARGO_EMPTY || stack == null) {
            return;
        }
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entityLm);
        }
        tessellator.startDrawingQuads();
        drawHookOrClamp(tessellator, ownerEntity, cargoType, stack, cargo3D, localZ, 0.0, light, reinforced);
        tessellator.draw();
        GL11.glPopAttrib();
        GL11.glPopMatrix();

        float facing = (cargoType == EntityZiplineCargo.CARGO_CHEST) ? (cableYaw + 90.0f) : cableYaw;
        renderSlotWithLocalOffset(tessellator, renderBlocks, ownerEntity, cargoType, stack, cargo3D, facing, localZ, 0.0, cableYaw, light, lightmapEnabled, entityLm, partialTick);
    }

    private static CargoIconBoundsCache.SpriteMetrics resolveMetrics(Entity entity, ItemStack stack) {
        ItemModel model = ItemModelDispatcher.getInstance().getDispatch(stack);
        IconCoordinate icon = (model != null) ? model.getIcon(entity, stack) : null;
        return CargoIconBoundsCache.getMetrics(icon);
    }

    private static void drawHookOrClamp(Tessellator tessellator, Entity entity, int cargoType, ItemStack stack,
                                        boolean cargo3D, double localZ, double offsetY,
                                        float light, boolean reinforced) {
        if (cargoType != EntityZiplineCargo.CARGO_ITEM || stack == null) {
            return;
        }
        if (cargo3D || isBlockModel3D(stack)) {
            return;
        }
        ItemModel model = ItemModelDispatcher.getInstance().getDispatch(stack);
        if (!(model instanceof ItemModelStandard)) {
            return;
        }
        CargoIconBoundsCache.SpriteMetrics m = resolveMetrics(entity, stack);
        if (isFlatHorizontalItem(stack, m) || isRailOrLadder(stack)) {
            return;
        }
        boolean invertedBotanical = isInvertedBotanicalOrRod(stack);
        if (invertedBotanical && m.splitBottom) {
            return;
        }
        if (!invertedBotanical && isCrossbarFlushItem(stack, m)) {
            return;
        }
        float pegR = reinforced ? 0.24f * light : 0.28f * light;
        float pegG = reinforced ? 0.26f * light : 0.31f * light;
        float pegB = reinforced ? 0.31f * light : 0.36f * light;
        PulleyVisualHelper.drawBox(tessellator, -0.022, -0.43 + offsetY, localZ - 0.022, 0.022, -0.36 + offsetY, localZ + 0.022, pegR, pegG, pegB);
    }

    private static void renderSlotWithLocalOffset(Tessellator tessellator, RenderBlocks renderBlocks,
                                                  Entity entity, int cargoType, ItemStack stack, boolean cargo3D,
                                                  float cargoYaw, double localZ, double offsetY, float cableYaw,
                                                  float light, boolean lightmapEnabled, int entityLm, float partialTick) {
        GL11.glPushMatrix();
        GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
        GL11.glTranslated(0.0, offsetY, localZ);
        GL11.glRotatef(cableYaw, 0.0f, 1.0f, 0.0f);
        renderSlotContents(tessellator, renderBlocks, entity, cargoType, stack, cargo3D, cargoYaw, cableYaw, light, lightmapEnabled, entityLm, partialTick);
        GL11.glPopMatrix();
    }

    private static void renderSlotContents(Tessellator tessellator, RenderBlocks renderBlocks,
                                           Entity entity, int cargoType, ItemStack stack, boolean cargo3D,
                                           float cargoYaw, float cableYaw, float light,
                                           boolean lightmapEnabled, int entityLm, float partialTick) {
        if (cargo3D && EntityZiplineCargo.isFireflyLanternStack(stack)) {
            render3DFireflyLantern(tessellator, renderBlocks, entity, stack, cableYaw, light, lightmapEnabled, entityLm, partialTick);
            return;
        }
        if (isBlockModel3D(stack)) {
            Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
            int meta = stack.getMetadata();
            if (block != null && block.getLogic() instanceof BlockLogicSlab && stack.stackSize >= 2) {
                BlockLogicSlab slab = (BlockLogicSlab) block.getLogic();
                if (slab.modelBlock != null) {
                    meta = (slab instanceof BlockLogicSlabPainted) ? ((meta >> 4) & 0xF) : slab.modelBlockMetadata;
                    block = slab.modelBlock;
                }
            }
            BlockModel<?> model = block != null ? BlockModelDispatcher.getInstance().getDispatch(block) : null;
            AABB bounds = model != null ? model.getBlockBoundsForItemRender() : null;
            BlockLogic logic = block != null ? block.getLogic() : null;
            float scale = 0.52f;
            boolean invert3D = (logic instanceof BlockLogicStairs) || (logic instanceof BlockLogicBrazier);
            double minY = bounds != null ? bounds.minY : 0.0;
            double maxY = resolveModelMaxY(model, bounds);
            double cx = bounds != null ? ((bounds.minX + bounds.maxX) * 0.5 - 0.5) : 0.0;
            double cz = bounds != null ? ((bounds.minZ + bounds.maxZ) * 0.5 - 0.5) : 0.0;
            float renderYaw = cargoYaw;
            double extraShiftY = 0.0;
            if (logic instanceof BlockLogicFence || logic instanceof BlockLogicFenceThin) {
                renderYaw = cableYaw + 90.0f;
            } else if (logic instanceof BlockLogicFenceGate) {
                renderYaw = cableYaw + 90.0f;
                extraShiftY = -0.0625;
            } else if (!invert3D && (model instanceof BlockModelLayer || logic instanceof BlockLogicTrapDoor)) {
                extraShiftY = 0.25;
            }
            double yOffset = invert3D
                ? (-0.36 - scale * (0.5 - minY))
                : (-0.36 - scale * (maxY - 0.5 + extraShiftY));
            renderMiniatureBlock(tessellator, renderBlocks, entity, block, meta, yOffset, cx, cz, scale, invert3D, renderYaw, light, lightmapEnabled, entityLm, partialTick);
            return;
        }

        render2DOrSpecialItem(tessellator, renderBlocks, entity, stack, cargoYaw, cableYaw, light, lightmapEnabled, entityLm, partialTick);
    }

    private void renderMergedDoubleChest(Tessellator tessellator, EntityZiplineCargo entity,
                                         ItemStack chestStack, float chestYaw, float light,
                                         boolean lightmapEnabled, int entityLm, float partialTick) {
        if (!(chestStack.getItem() instanceof ItemBlock<?>)) {
            return;
        }
        Block<?> block = ((ItemBlock<?>) chestStack.getItem()).getBlock();
        BlockModel<?> model = block != null ? BlockModelDispatcher.getInstance().getDispatch(block) : null;
        if (!(model instanceof BlockModelChest<?>)) {
            renderSlotContents(tessellator, SHARED_RENDER_BLOCKS, entity, EntityZiplineCargo.CARGO_CHEST, chestStack, false, chestYaw, chestYaw, light, lightmapEnabled, entityLm, partialTick);
            return;
        }

        BlockModelChest<?> chestModel = (BlockModelChest<?>) model;
        int colorBits = chestStack.getMetadata() & ~0x0F;
        int baseDirMeta = colorBits | BlockLogicChest.getMetaWithDirection(0, Direction.SOUTH);
        int leftMeta = colorBits | BlockLogicChest.getMetaWithType(baseDirMeta, BlockLogicChest.Type.LEFT);
        int rightMeta = colorBits | BlockLogicChest.getMetaWithType(baseDirMeta, BlockLogicChest.Type.RIGHT);
        WorldSource chestMetaWorld = new ChestMetaWorldSource(leftMeta, rightMeta);

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        Lighting.enableLight();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);

        float scale = 0.52f;
        GL11.glTranslated(0.0, -0.36 - scale * 0.5, 0.0);
        float sway = entity.getState() == EntityZiplineCargo.STATE_MOVING
            ? (float) Math.sin((entity.tickCount + partialTick) * 0.25f) * 3.5f
            : 0.0f;
        GL11.glRotatef(-chestYaw, 0.0f, 1.0f, 0.0f);
        GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
        GL11.glScalef(scale, scale, scale);

        float shade = 1.0f;
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entityLm);
        } else {
            shade = light;
        }

        TextureRegistry.blockAtlas.bind();
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        drawDoubleChestHalf(tessellator, chestModel, chestMetaWorld, 0, -1.0, 0.0, true, false, shade);
        drawDoubleChestHalf(tessellator, chestModel, chestMetaWorld, 1, 0.0, 1.0, false, true, shade);

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static void drawDoubleChestHalf(Tessellator tessellator, BlockModelChest<?> model, WorldSource ws,
                                            int wx, double x0, double x1,
                                            boolean drawWest, boolean drawEast, float shade) {
        IconCoordinate top = model.getBlockTexture(ws, wx, 0, 0, Side.TOP);
        IconCoordinate bot = model.getBlockTexture(ws, wx, 0, 0, Side.BOTTOM);
        IconCoordinate south = model.getBlockTexture(ws, wx, 0, 0, Side.SOUTH);
        IconCoordinate north = model.getBlockTexture(ws, wx, 0, 0, Side.NORTH);
        IconCoordinate west = drawWest ? model.getBlockTexture(ws, wx, 0, 0, Side.WEST) : null;
        IconCoordinate east = drawEast ? model.getBlockTexture(ws, wx, 0, 0, Side.EAST) : null;

        tessellator.startDrawingQuads();
        // Top (+Y)
        if (top != null) {
            tessellator.setNormal(0.0f, 1.0f, 0.0f);
            tessellator.setColorOpaque_F(shade, shade, shade);
            tessellator.addVertexWithUV(x0, 0.5, -0.5, top.getIconUMin(), top.getIconVMin());
            tessellator.addVertexWithUV(x0, 0.5, 0.5, top.getIconUMin(), top.getIconVMax());
            tessellator.addVertexWithUV(x1, 0.5, 0.5, top.getIconUMax(), top.getIconVMax());
            tessellator.addVertexWithUV(x1, 0.5, -0.5, top.getIconUMax(), top.getIconVMin());
        }
        // Bottom (-Y)
        if (bot != null) {
            tessellator.setNormal(0.0f, -1.0f, 0.0f);
            tessellator.setColorOpaque_F(0.6f * shade, 0.6f * shade, 0.6f * shade);
            tessellator.addVertexWithUV(x0, -0.5, -0.5, bot.getIconUMin(), bot.getIconVMax());
            tessellator.addVertexWithUV(x1, -0.5, -0.5, bot.getIconUMax(), bot.getIconVMax());
            tessellator.addVertexWithUV(x1, -0.5, 0.5, bot.getIconUMax(), bot.getIconVMin());
            tessellator.addVertexWithUV(x0, -0.5, 0.5, bot.getIconUMin(), bot.getIconVMin());
        }
        // Front (+Z = SOUTH)
        if (south != null) {
            tessellator.setNormal(0.0f, 0.0f, 1.0f);
            tessellator.setColorOpaque_F(0.85f * shade, 0.85f * shade, 0.85f * shade);
            tessellator.addVertexWithUV(x0, 0.5, 0.5, south.getIconUMin(), south.getIconVMin());
            tessellator.addVertexWithUV(x0, -0.5, 0.5, south.getIconUMin(), south.getIconVMax());
            tessellator.addVertexWithUV(x1, -0.5, 0.5, south.getIconUMax(), south.getIconVMax());
            tessellator.addVertexWithUV(x1, 0.5, 0.5, south.getIconUMax(), south.getIconVMin());
        }
        // Back (-Z = NORTH)
        if (north != null) {
            tessellator.setNormal(0.0f, 0.0f, -1.0f);
            tessellator.setColorOpaque_F(0.85f * shade, 0.85f * shade, 0.85f * shade);
            tessellator.addVertexWithUV(x1, 0.5, -0.5, north.getIconUMin(), north.getIconVMin());
            tessellator.addVertexWithUV(x1, -0.5, -0.5, north.getIconUMin(), north.getIconVMax());
            tessellator.addVertexWithUV(x0, -0.5, -0.5, north.getIconUMax(), north.getIconVMax());
            tessellator.addVertexWithUV(x0, 0.5, -0.5, north.getIconUMax(), north.getIconVMin());
        }
        // West (-X)
        if (west != null) {
            tessellator.setNormal(-1.0f, 0.0f, 0.0f);
            tessellator.setColorOpaque_F(0.75f * shade, 0.75f * shade, 0.75f * shade);
            tessellator.addVertexWithUV(x0, 0.5, -0.5, west.getIconUMin(), west.getIconVMin());
            tessellator.addVertexWithUV(x0, -0.5, -0.5, west.getIconUMin(), west.getIconVMax());
            tessellator.addVertexWithUV(x0, -0.5, 0.5, west.getIconUMax(), west.getIconVMax());
            tessellator.addVertexWithUV(x0, 0.5, 0.5, west.getIconUMax(), west.getIconVMin());
        }
        // East (+X)
        if (east != null) {
            tessellator.setNormal(1.0f, 0.0f, 0.0f);
            tessellator.setColorOpaque_F(0.75f * shade, 0.75f * shade, 0.75f * shade);
            tessellator.addVertexWithUV(x1, 0.5, 0.5, east.getIconUMin(), east.getIconVMin());
            tessellator.addVertexWithUV(x1, -0.5, 0.5, east.getIconUMin(), east.getIconVMax());
            tessellator.addVertexWithUV(x1, -0.5, -0.5, east.getIconUMax(), east.getIconVMax());
            tessellator.addVertexWithUV(x1, 0.5, -0.5, east.getIconUMax(), east.getIconVMin());
        }
        tessellator.draw();
    }

    private static double resolveModelMaxY(BlockModel<?> model, AABB bounds) {
        double fallback = (bounds != null) ? bounds.maxY : 1.0;
        if (model == null || !model.getClass().getName().endsWith("BlockModelDFJava")) {
            return fallback;
        }
        Double cached = DRAGONFLY_MAX_Y_CACHE.get(model);
        if (cached != null) {
            return cached;
        }
        double resolved = fallback;
        try {
            Object baseModel = readFieldRecursive(model, "baseModel");
            Object compiled = (baseModel != null) ? readFieldRecursive(baseModel, "compiled") : null;
            Object elementsObj = (compiled != null) ? readFieldRecursive(compiled, "elements") : null;
            if (elementsObj instanceof Object[]) {
                Object[] elements = (Object[]) elementsObj;
                double maxFound = 0.0;
                for (Object el : elements) {
                    if (el == null) continue;
                    Object val = readFieldRecursive(el, "maxY");
                    if (val instanceof Number) {
                        double yv = ((Number) val).doubleValue();
                        if (yv > maxFound && yv <= 1.05) {
                            maxFound = yv;
                        }
                    }
                }
                if (maxFound > 0.05) {
                    resolved = maxFound;
                }
            }
        } catch (Throwable ignored) {
            resolved = fallback;
        }
        DRAGONFLY_MAX_Y_CACHE.put(model, resolved);
        return resolved;
    }

    private static Object readFieldRecursive(Object target, String name) {
        Class<?> cls = target.getClass();
        while (cls != null && cls != Object.class) {
            try {
                Field f = cls.getDeclaredField(name);
                f.setAccessible(true);
                return f.get(target);
            } catch (NoSuchFieldException e) {
                cls = cls.getSuperclass();
            } catch (Throwable t) {
                return null;
            }
        }
        return null;
    }

    private static boolean isBlockModel3D(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock<?>)) {
            return false;
        }
        Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
        if (block == null) {
            return false;
        }
        BlockModel<?> model = BlockModelDispatcher.getInstance().getDispatch(block);
        return model != null && model.shouldItemRender3d();
    }

    private static boolean isFlatHorizontalItem(ItemStack stack, CargoIconBoundsCache.SpriteMetrics m) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.ROPE
                || item instanceof ItemCargoBundle
                || item instanceof ItemTool
                || item instanceof ItemToolSword
                || item instanceof ItemToolShears
                || item instanceof ItemBow
                || item instanceof ItemFishingRod
                || item instanceof ItemFireStriker
                || item == Items.STICK
                || item == Items.BONE
                || item == Items.AMMO_ARROW
                || item == Items.AMMO_ARROW_GOLD
                || item == Items.AMMO_ARROW_PURPLE
                || item == Items.FLAG
                || item == Items.PAINTBRUSH
                || item == Items.WAND_MONSTER_SPAWNER
                || item == Items.HANDCANNON_UNLOADED
                || item == Items.HANDCANNON_LOADED
                || item == ZiplineMod.ZIPLINE_WRENCH) {
            return true;
        }
        return m != null && m.diagonalRod && !(item instanceof ItemBlock<?>);
    }

    private static boolean isRailOrLadder(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock<?>)) {
            return false;
        }
        Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
        if (block == null) {
            return false;
        }
        BlockLogic logic = block.getLogic();
        return logic instanceof BlockLogicRail || logic instanceof BlockLogicLadder;
    }

    private static boolean isInvertedBotanicalOrRod(ItemStack stack) {
        if (stack == null || !(stack.getItem() instanceof ItemBlock<?>)) {
            return false;
        }
        Block<?> block = ((ItemBlock<?>) stack.getItem()).getBlock();
        if (block == null) {
            return false;
        }
        BlockLogic logic = block.getLogic();
        // Exclude algae & cobweb so they hang upright
        if (logic instanceof BlockLogicAlgae || logic instanceof BlockLogicCobweb) {
            return false;
        }
        return logic instanceof BlockLogicTorch
            || logic instanceof BlockLogicCandle
            || logic instanceof BlockLogicLever
            || logic instanceof BlockLogicFlower
            || logic instanceof BlockLogicSpikes;
    }

    private static void renderMiniatureBlock(Tessellator tessellator, RenderBlocks renderBlocks, Entity entity,
                                             Block<?> block, int meta,
                                             double yOffset, double cx, double cz, float scale,
                                             boolean invert3D, float cargoYaw, float light,
                                             boolean lightmapEnabled, int entityLm, float partialTick) {
        if (block == null) {
            return;
        }
        BlockModel<?> model = BlockModelDispatcher.getInstance().getDispatch(block);
        if (model == null) {
            return;
        }

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT);
        Lighting.enableLight();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);

        GL11.glTranslated(0.0, yOffset, 0.0);
        boolean moving = (entity instanceof EntityZiplineCargo)
            ? ((EntityZiplineCargo) entity).getState() == EntityZiplineCargo.STATE_MOVING
            : ((entity.x - entity.xo) * (entity.x - entity.xo) + (entity.z - entity.zo) * (entity.z - entity.zo)) > 0.0005;
        float sway = moving ? (float) Math.sin((entity.tickCount + partialTick) * 0.25f) * 3.5f : 0.0f;
        GL11.glRotatef(-cargoYaw, 0.0f, 1.0f, 0.0f);
        GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
        if (invert3D) {
            GL11.glRotatef(180.0f, 0.0f, 0.0f, 1.0f);
        }
        GL11.glScalef(scale, scale, scale);
        if (Math.abs(cx) > 1.0e-4 || Math.abs(cz) > 1.0e-4) {
            GL11.glTranslated(-cx, 0.0, -cz);
        }

        float brightness = 1.0f;
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entityLm);
        } else {
            brightness = light;
        }

        TextureRegistry.blockAtlas.bind();
        renderBlocks.useInventoryTint = true;
        BlockModel.setRenderBlocks(renderBlocks);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        model.renderBlockOnInventory(tessellator, meta, brightness, null);

        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static boolean isCrossbarFlushItem(ItemStack stack, CargoIconBoundsCache.SpriteMetrics m) {
        if (stack == null || stack.getItem() == null) {
            return false;
        }
        Item item = stack.getItem();
        if (item == Items.REPEATER || item == ZiplineMod.ZIPLINE_MAGNET) {
            return true;
        }
        if (item instanceof IArmorItem && ((IArmorItem) item).getArmorPiece() != IArmorItem.PIECE_HEAD) {
            return true;
        }
        return m != null && m.splitTop;
    }

    private static void render3DFireflyLantern(Tessellator tessellator, RenderBlocks renderBlocks,
                                               Entity entity, ItemStack stack,
                                               float cableYaw, float light,
                                               boolean lightmapEnabled, int entityLm, float partialTick) {
        Block<?> block = null;
        if (stack.getItem() instanceof ItemBlock<?>) {
            block = ((ItemBlock<?>) stack.getItem()).getBlock();
        } else if (stack.getItem() instanceof ItemPlaceable) {
            block = ((ItemPlaceable) stack.getItem()).blockToPlace;
        }
        BlockModel<?> model = (block != null) ? BlockModelDispatcher.getInstance().getDispatch(block) : null;
        if (model == null) {
            render2DOrSpecialItem(tessellator, renderBlocks, entity, stack, cableYaw, cableYaw, light, lightmapEnabled, entityLm, partialTick);
            return;
        }

        boolean moving = (entity instanceof EntityZiplineCargo)
            ? ((EntityZiplineCargo) entity).getState() == EntityZiplineCargo.STATE_MOVING
            : ((entity.x - entity.xo) * (entity.x - entity.xo) + (entity.z - entity.zo) * (entity.z - entity.zo)) > 0.0005;
        float sway = moving ? (float) Math.sin((entity.tickCount + partialTick) * 0.25f) * 3.5f : 0.0f;

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_COLOR_BUFFER_BIT);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glEnable(GL11.GL_ALPHA_TEST);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        GL11.glTranslated(0.0, -0.36, 0.0);
        GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
        GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
        GL11.glScalef(0.78f, 0.78f, 0.78f);
        // BlockModelLantern: the top of the handle is at y = 0.625 of the block. Translating by exactly -0.625 puts it
        // flush against the crossbar underside (-0.36): -0.620 sank it 0.004 into the bar, -0.632 left a 0.0055 gap.
        GL11.glTranslated(-0.5, -0.625, -0.5);

        TextureRegistry.blockAtlas.bind();
        WorldSource prevAccess = renderBlocks.blockAccess;
        try {
            renderBlocks.blockAccess = LANTERN_WORLD_SOURCE;
            BlockModel.setRenderBlocks(renderBlocks);
            GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
            tessellator.startDrawingQuads();
            model.render(tessellator, 0, 0, 0);
            tessellator.draw();
        } finally {
            renderBlocks.blockAccess = prevAccess;
        }

        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static void render2DOrSpecialItem(Tessellator tessellator, RenderBlocks renderBlocks,
                                              Entity entity, ItemStack stack,
                                              float cargoYaw, float cableYaw, float light,
                                              boolean lightmapEnabled, int entityLm, float partialTick) {
        ItemModel model = ItemModelDispatcher.getInstance().getDispatch(stack);
        if (model == null) {
            return;
        }

        IconCoordinate icon = model.getIcon(entity, stack);
        CargoIconBoundsCache.SpriteMetrics m = CargoIconBoundsCache.getMetrics(icon);
        boolean flatHoriz = isFlatHorizontalItem(stack, m);
        boolean railOrLadder = !flatHoriz && isRailOrLadder(stack);
        boolean invertedBotanical = !flatHoriz && !railOrLadder && isInvertedBotanicalOrRod(stack);
        boolean crossbarFlush = !flatHoriz && !railOrLadder && !invertedBotanical && isCrossbarFlushItem(stack, m);

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LIGHTING_BIT | GL11.GL_COLOR_BUFFER_BIT);
        Lighting.enableLight();
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_COLOR_MATERIAL);

        boolean moving = (entity instanceof EntityZiplineCargo)
            ? ((EntityZiplineCargo) entity).getState() == EntityZiplineCargo.STATE_MOVING
            : ((entity.x - entity.xo) * (entity.x - entity.xo) + (entity.z - entity.zo) * (entity.z - entity.zo)) > 0.0005;
        float sway = moving ? (float) Math.sin((entity.tickCount + partialTick) * 0.28f) * 4.2f : 0.0f;

        if (!(model instanceof ItemModelStandard)) {
            GL11.glTranslated(0.0, -0.58, 0.0);
            GL11.glRotatef(-cargoYaw, 0.0f, 1.0f, 0.0f);
            GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
            GL11.glScalef(0.65f, 0.65f, 0.65f);

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            float brightness = 1.0f;
            if (lightmapEnabled) {
                LightmapHelper.setLightmapCoord(entityLm);
            } else {
                brightness = light;
            }
            renderBlocks.useInventoryTint = true;
            BlockModel.setRenderBlocks(renderBlocks);
            GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
            SHARED_RANDOM.setSeed(187L);
            model.renderAsItemEntity(tessellator, entity, SHARED_RANDOM, stack, 1, 0.0f, brightness, partialTick);
        } else {
            if (flatHoriz) {
                GL11.glTranslated(0.0, -0.378, 0.0);
                GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
                GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
                GL11.glRotatef(90.0f, 1.0f, 0.0f, 0.0f);
                GL11.glScalef(0.56f, 0.56f, 0.56f);
                GL11.glTranslated(-(1.0 - m.centerMassX), -(1.0 - m.centerMassY), 0.03125);
            } else if (railOrLadder) {
                GL11.glTranslated(0.0, -0.36, 0.0);
                GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
                GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
                GL11.glScalef(0.54f, 0.54f, 0.54f);
                GL11.glTranslated(-0.5, -(1.0 - m.topEmpty), 0.03125);
            } else if (invertedBotanical) {
                GL11.glTranslated(0.0, m.splitBottom ? -0.36 : -0.43, 0.0);
                GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
                GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
                GL11.glRotatef(180.0f, 0.0f, 0.0f, 1.0f);
                GL11.glScalef(0.54f, 0.54f, 0.54f);
                GL11.glTranslated(-(1.0 - m.bottomAnchorX), -m.bottomEmpty, 0.03125);
            } else if (crossbarFlush) {
                GL11.glTranslated(0.0, -0.36, 0.0);
                GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
                GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
                GL11.glScalef(0.54f, 0.54f, 0.54f);
                GL11.glTranslated(-(1.0 - m.topAnchorX), -(1.0 - m.topEmpty), 0.03125);
            } else {
                GL11.glTranslated(0.0, -0.43, 0.0);
                GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
                GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
                GL11.glScalef(0.54f, 0.54f, 0.54f);
                GL11.glTranslated(-(1.0 - m.topAnchorX), -(1.0 - m.topEmpty), 0.03125);
            }

            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

            float brightness = 1.0f;
            if (lightmapEnabled) {
                LightmapHelper.setLightmapCoord(entityLm);
            } else if (!Minecraft.getMinecraft().fullbright) {
                brightness = light;
            }

            renderBlocks.useInventoryTint = true;
            BlockModel.setRenderBlocks(renderBlocks);
            GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
            ((ItemModelStandard) model).renderItemInWorld(tessellator, entity, stack, brightness, 1.0f, false);
        }

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static final class ChestMetaWorldSource implements WorldSource {
        private final int leftMeta;
        private final int rightMeta;

        ChestMetaWorldSource(int leftMeta, int rightMeta) {
            this.leftMeta = leftMeta;
            this.rightMeta = rightMeta;
        }

        @Override public int getBlockId(int x, int y, int z) { return 0; }
        @Override public Block<?> getBlock(int x, int y, int z) { return null; }
        @Override public TileEntity getTileEntity(int x, int y, int z) { return null; }
        @Override public float getBrightness(int x, int y, int z, int min) { return 1.0f; }
        @Override public int getLightmapCoord(int x, int y, int z, int min) { return 0; }
        @Override public int getLightmapCoord(int block, int sky) { return 0; }
        @Override public float getLightBrightness(int x, int y, int z) { return 1.0f; }
        @Override public int getBlockMetadata(int x, int y, int z) { return x == 0 ? leftMeta : rightMeta; }
        @Override public Material getBlockMaterial(int x, int y, int z) { return Material.wood; }
        @Override public boolean isBlockOpaqueCube(int x, int y, int z) { return true; }
        @Override public boolean isBlockNormalCube(int x, int y, int z) { return true; }
        @Override public double getBlockTemperature(int x, int z) { return 0.5; }
        @Override public double getBlockHumidity(int x, int z) { return 0.5; }
        @Override public SeasonManager getSeasonManager() { return null; }
        @Override public Biome getBlockBiome(int x, int y, int z) { return null; }
        @Override public int getSavedLightValue(LightLayer layer, int x, int y, int z) { return 15; }
        @Override public boolean isRetro() { return false; }
    }
}
