package com.bta.zipline.client;

import com.bta.zipline.entity.EntityZiplineTrolley;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.Tessellator;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class EntityRendererZiplineTrolley extends EntityRenderer<EntityZiplineTrolley> {

    @Override
    public void render(Tessellator tessellator, EntityZiplineTrolley entity,
                       double x, double y, double z, float yaw, float partialTick) {
        if (entity == null) {
            return;
        }

        float interpYaw = entity.yRotO + (entity.yRot - entity.yRotO) * partialTick;
        float light = 1.0f;
        if (entity.world != null) {
            light = Math.max(0.22f, entity.world.getLightBrightness(
                (int) Math.floor(entity.x),
                (int) Math.floor(entity.y),
                (int) Math.floor(entity.z)
            ));
        }

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-interpYaw, 0.0f, 1.0f, 0.0f);

        boolean lightmapWasEnabled = LightmapHelper.isLightmapEnabled();
        if (lightmapWasEnabled) {
            LightmapHelper.setLightmapCoord(LightmapHelper.getLightmapCoord(15, 15));
        }

        tessellator.startDrawingQuads();

        if (entity.isUsingPulley()) {
            // Iron pulley wheel housing around cable (y: -0.06 .. +0.16)
            drawBox(tessellator, -0.08, -0.06, -0.10, 0.08, 0.16, 0.10,
                0.62f * light, 0.66f * light, 0.72f * light);

            // Vertical iron stem down to handlebar
            drawBox(tessellator, -0.03, -0.34, -0.03, 0.03, -0.06, 0.03,
                0.46f * light, 0.50f * light, 0.56f * light);

            // Horizontal wooden/leather handlebar
            drawBox(tessellator, -0.34, -0.40, -0.04, 0.34, -0.33, 0.04,
                0.58f * light, 0.38f * light, 0.20f * light);

            // Leather grip endcaps
            drawBox(tessellator, -0.36, -0.405, -0.045, -0.22, -0.325, 0.045,
                0.42f * light, 0.24f * light, 0.12f * light);
            drawBox(tessellator, 0.22, -0.405, -0.045, 0.36, -0.325, 0.045,
                0.42f * light, 0.24f * light, 0.12f * light);
        } else {
            // Bare-hand leather/cloth grip sleeve around the cable (no metal pulley wheel)
            drawBox(tessellator, -0.10, -0.08, -0.08, 0.10, 0.08, 0.08,
                0.42f * light, 0.24f * light, 0.12f * light);
            drawBox(tessellator, -0.16, -0.16, -0.045, 0.16, -0.08, 0.045,
                0.52f * light, 0.32f * light, 0.16f * light);
        }

        tessellator.draw();

        if (lightmapWasEnabled && entity.world != null) {
            LightmapHelper.setLightmapCoord(entity.world.getLightmapCoord(
                (int) Math.floor(entity.x),
                (int) Math.floor(entity.y),
                (int) Math.floor(entity.z),
                0
            ));
        }

        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static void drawBox(Tessellator t,
                                double x0, double y0, double z0,
                                double x1, double y1, double z1,
                                float r, float g, float b) {
        // Top
        t.setColorOpaque_F(r, g, b);
        t.addVertex(x0, y1, z0); t.addVertex(x1, y1, z0); t.addVertex(x1, y1, z1); t.addVertex(x0, y1, z1);
        // Bottom
        t.setColorOpaque_F(r * 0.7f, g * 0.7f, b * 0.7f);
        t.addVertex(x0, y0, z0); t.addVertex(x0, y0, z1); t.addVertex(x1, y0, z1); t.addVertex(x1, y0, z0);
        // North/South
        t.setColorOpaque_F(r * 0.85f, g * 0.85f, b * 0.85f);
        t.addVertex(x0, y0, z0); t.addVertex(x1, y0, z0); t.addVertex(x1, y1, z0); t.addVertex(x0, y1, z0);
        t.addVertex(x0, y0, z1); t.addVertex(x0, y1, z1); t.addVertex(x1, y1, z1); t.addVertex(x1, y0, z1);
        // West/East
        t.setColorOpaque_F(r * 0.78f, g * 0.78f, b * 0.78f);
        t.addVertex(x0, y0, z0); t.addVertex(x0, y1, z0); t.addVertex(x0, y1, z1); t.addVertex(x0, y0, z1);
        t.addVertex(x1, y0, z0); t.addVertex(x1, y0, z1); t.addVertex(x1, y1, z1); t.addVertex(x1, y1, z0);
    }
}
