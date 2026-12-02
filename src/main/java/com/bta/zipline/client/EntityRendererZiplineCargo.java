package com.bta.zipline.client;

import com.bta.zipline.entity.EntityZiplineCargo;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.RenderBlocks;
import net.minecraft.client.render.block.model.BlockModel;
import net.minecraft.client.render.block.model.BlockModelDispatcher;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.item.model.ItemModel;
import net.minecraft.client.render.item.model.ItemModelDispatcher;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.client.render.texture.stitcher.TextureRegistry;
import net.minecraft.core.block.Block;
import net.minecraft.core.block.Blocks;
import net.minecraft.core.item.ItemStack;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.util.Random;

@Environment(EnvType.CLIENT)
public class EntityRendererZiplineCargo extends EntityRenderer<EntityZiplineCargo> {
    private final RenderBlocks renderBlocks = new RenderBlocks();
    private final Random renderRandom = new Random();

    public EntityRendererZiplineCargo() {
        this.shadowSize = 0.0f;
    }

    @Override
    public void render(Tessellator tessellator, EntityZiplineCargo entity,
                       double x, double y, double z, float yaw, float partialTick) {
        if (entity == null) {
            return;
        }

        float interpYaw = entity.yRotO + (entity.yRot - entity.yRotO) * partialTick;
        float light = 1.0f;
        if (entity.world != null) {
            light = Math.max(0.24f, entity.world.getLightBrightness(
                (int) Math.floor(entity.x),
                (int) Math.floor(entity.y),
                (int) Math.floor(entity.z)
            ));
        }

        boolean lightmapEnabled = LightmapHelper.isLightmapEnabled();

        // 1. Draw trolley pulley wheel + cargo hook/yoke around cable
        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-interpYaw, 0.0f, 1.0f, 0.0f);

        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(LightmapHelper.getLightmapCoord(15, 15));
        }

        tessellator.startDrawingQuads();
        if (entity.isReinforced()) {
            // Reinforced dark steel wheel housing + golden wheel accents + steel yoke
            drawBox(tessellator, -0.085, -0.06, -0.105, 0.085, 0.16, 0.105,
                0.28f * light, 0.31f * light, 0.36f * light);
            drawBox(tessellator, -0.095, -0.02, -0.065, 0.095, 0.12, 0.065,
                0.90f * light, 0.72f * light, 0.22f * light);
            drawBox(tessellator, -0.032, -0.30, -0.032, 0.032, -0.06, 0.032,
                0.26f * light, 0.29f * light, 0.34f * light);
            drawBox(tessellator, -0.17, -0.36, -0.055, 0.17, -0.30, 0.055,
                0.86f * light, 0.68f * light, 0.20f * light);
        } else {
            // Iron pulley wheel housing around cable
            drawBox(tessellator, -0.08, -0.06, -0.10, 0.08, 0.16, 0.10,
                0.62f * light, 0.66f * light, 0.72f * light);
            // Hook stem down to cargo bracket
            drawBox(tessellator, -0.03, -0.30, -0.03, 0.03, -0.06, 0.03,
                0.46f * light, 0.50f * light, 0.56f * light);
            // Reinforced iron cargo yoke crossbar
            drawBox(tessellator, -0.16, -0.36, -0.05, 0.16, -0.30, 0.05,
                0.38f * light, 0.42f * light, 0.48f * light);
        }
        tessellator.draw();

        if (lightmapEnabled && entity.world != null) {
            LightmapHelper.setLightmapCoord(entity.getLightmapCoord(partialTick));
        }
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glPopAttrib();
        GL11.glPopMatrix();

        // 2. Draw attached miniature Chest OR Vanilla/Modded Item/Block
        int cargoType = entity.getCargoType();
        ItemStack stack = entity.getDisplayStack();
        if (cargoType == EntityZiplineCargo.CARGO_CHEST) {
            renderMiniatureChest(tessellator, entity, stack, x, y, z, light, lightmapEnabled, partialTick);
        } else if (cargoType == EntityZiplineCargo.CARGO_ITEM && stack != null) {
            renderSuspendedItem(tessellator, entity, stack, x, y, z, light, lightmapEnabled, partialTick);
        }
    }

    private void renderMiniatureChest(Tessellator tessellator, EntityZiplineCargo entity,
                                      ItemStack stack, double x, double y, double z,
                                      float light, boolean lightmapEnabled, float partialTick) {
        Block<?> chestBlock = Blocks.CHEST_PLANKS_OAK;
        int meta = 0;
        if (stack != null && stack.itemID > 0 && stack.itemID < Blocks.blocksList.length && Blocks.blocksList[stack.itemID] != null) {
            chestBlock = Blocks.blocksList[stack.itemID];
            meta = stack.getMetadata();
        }
        BlockModel<?> model = BlockModelDispatcher.getInstance().getDispatch(chestBlock);
        if (model == null) {
            return;
        }

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glTranslated(x, y - 0.64, z);
        float sway = entity.getState() == EntityZiplineCargo.STATE_MOVING
            ? (float) Math.sin((entity.tickCount + partialTick) * 0.25f) * 3.5f
            : 0.0f;
        GL11.glRotatef(-entity.getCargoFacingYaw(), 0.0f, 1.0f, 0.0f);
        GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
        GL11.glScalef(0.56f, 0.56f, 0.56f);

        float brightness = 1.0f;
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entity.getLightmapCoord(partialTick));
        } else {
            brightness = light;
        }

        TextureRegistry.blockAtlas.bind();
        BlockModel.setRenderBlocks(this.renderBlocks);
        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        model.renderBlockOnInventory(tessellator, meta, brightness, null);

        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private void renderSuspendedItem(Tessellator tessellator, EntityZiplineCargo entity,
                                     ItemStack stack, double x, double y, double z,
                                     float light, boolean lightmapEnabled, float partialTick) {
        ItemModel model = ItemModelDispatcher.getInstance().getDispatch(stack);
        if (model == null) {
            return;
        }

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glTranslated(x, y - 0.60, z);
        float sway = entity.getState() == EntityZiplineCargo.STATE_MOVING
            ? (float) Math.sin((entity.tickCount + partialTick) * 0.28f) * 4.5f
            : 0.0f;
        GL11.glRotatef(-entity.getCargoFacingYaw(), 0.0f, 1.0f, 0.0f);
        GL11.glRotatef(sway, 0.0f, 0.0f, 1.0f);
        GL11.glScalef(0.85f, 0.85f, 0.85f);

        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);

        float brightness = 1.0f;
        if (lightmapEnabled) {
            LightmapHelper.setLightmapCoord(entity.getLightmapCoord(partialTick));
        } else if (!Minecraft.getMinecraft().fullbright) {
            brightness = light;
        }

        BlockModel.setRenderBlocks(this.renderBlocks);
        int renderCount = stack.stackSize > 16 ? 2 : 1;
        this.renderRandom.setSeed(187L);
        model.renderAsItemEntity(tessellator, entity, this.renderRandom, stack, renderCount, 0.0f, brightness, partialTick);

        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static void drawBox(Tessellator t,
                                double x0, double y0, double z0,
                                double x1, double y1, double z1,
                                float r, float g, float b) {
        t.setColorOpaque_F(r, g, b);
        t.addVertex(x0, y1, z0); t.addVertex(x1, y1, z0); t.addVertex(x1, y1, z1); t.addVertex(x0, y1, z1);
        t.setColorOpaque_F(r * 0.7f, g * 0.7f, b * 0.7f);
        t.addVertex(x0, y0, z0); t.addVertex(x0, y0, z1); t.addVertex(x1, y0, z1); t.addVertex(x1, y0, z0);
        t.setColorOpaque_F(r * 0.85f, g * 0.85f, b * 0.85f);
        t.addVertex(x0, y0, z0); t.addVertex(x1, y0, z0); t.addVertex(x1, y1, z0); t.addVertex(x0, y1, z0);
        t.addVertex(x0, y0, z1); t.addVertex(x0, y1, z1); t.addVertex(x1, y1, z1); t.addVertex(x1, y0, z1);
        t.setColorOpaque_F(r * 0.78f, g * 0.78f, b * 0.78f);
        t.addVertex(x0, y0, z0); t.addVertex(x0, y1, z0); t.addVertex(x0, y1, z1); t.addVertex(x0, y0, z1);
        t.addVertex(x1, y0, z0); t.addVertex(x1, y0, z1); t.addVertex(x1, y1, z1); t.addVertex(x1, y1, z0);
    }
}
