package com.bta.zipline.client;

import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.client.ZiplineHandsCompat.GripMode;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.core.entity.player.Player;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class EntityRendererZiplineTrolley extends EntityRenderer<EntityZiplineTrolley> {

    @Override
    public void render(Tessellator tessellator, EntityZiplineTrolley entity,
                       double x, double y, double z, float yaw, float partialTick) {
        if (entity == null) {
            return;
        }

        float cableYaw = lerpAngle(entity.yRotO, entity.yRot, partialTick);
        float riderYaw = cableYaw;
        if (ZiplineConfig.rotatePulleyWithPlayer && entity.passenger != null) {
            riderYaw = lerpAngle(entity.passenger.yRotO, entity.passenger.yRot, partialTick);
        }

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

        boolean lightmapWasEnabled = LightmapHelper.isLightmapEnabled();
        if (lightmapWasEnabled) {
            LightmapHelper.setLightmapCoord(LightmapHelper.getLightmapCoord(15, 15));
        }

        if (entity.isUsingPulley()) {
            boolean reinforced = entity.isReinforced();

            // 1. Upper pulley wheel housing aligned with the cable
            GL11.glPushMatrix();
            GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
            tessellator.startDrawingQuads();
            if (reinforced) {
                // Dark gunmetal steel casing + gleaming golden pulley wheel
                drawBox(tessellator, -0.085, -0.06, -0.105, 0.085, 0.16, 0.105,
                    0.28f * light, 0.31f * light, 0.36f * light);
                drawBox(tessellator, -0.095, -0.02, -0.065, 0.095, 0.12, 0.065,
                    0.90f * light, 0.72f * light, 0.22f * light);
            } else {
                drawBox(tessellator, -0.08, -0.06, -0.10, 0.08, 0.16, 0.10,
                    0.62f * light, 0.66f * light, 0.72f * light);
            }
            tessellator.draw();
            GL11.glPopMatrix();

            // 2. Lower swivel stem + handlebar rotated smoothly with rider yaw (or cable yaw when disabled)
            GL11.glPushMatrix();
            GL11.glRotatef(-riderYaw, 0.0f, 1.0f, 0.0f);
            tessellator.startDrawingQuads();
            if (reinforced) {
                drawBox(tessellator, -0.032, -0.34, -0.032, 0.032, -0.06, 0.032,
                    0.26f * light, 0.29f * light, 0.34f * light);
                // Golden swivel collar
                drawBox(tessellator, -0.055, -0.10, -0.055, 0.055, -0.05, 0.055,
                    0.88f * light, 0.70f * light, 0.22f * light);
                // Reinforced dark steel crossbar
                drawBox(tessellator, -0.34, -0.40, -0.04, 0.34, -0.33, 0.04,
                    0.34f * light, 0.37f * light, 0.43f * light);
                // Rich dark leather grips + gold endcaps
                drawBox(tessellator, -0.34, -0.405, -0.045, -0.20, -0.325, 0.045,
                    0.32f * light, 0.17f * light, 0.09f * light);
                drawBox(tessellator, 0.20, -0.405, -0.045, 0.34, -0.325, 0.045,
                    0.32f * light, 0.17f * light, 0.09f * light);
                drawBox(tessellator, -0.37, -0.41, -0.048, -0.33, -0.32, 0.048,
                    0.88f * light, 0.70f * light, 0.22f * light);
                drawBox(tessellator, 0.33, -0.41, -0.048, 0.37, -0.32, 0.048,
                    0.88f * light, 0.70f * light, 0.22f * light);
            } else {
                drawBox(tessellator, -0.03, -0.34, -0.03, 0.03, -0.06, 0.03,
                    0.46f * light, 0.50f * light, 0.56f * light);
                drawBox(tessellator, -0.34, -0.40, -0.04, 0.34, -0.33, 0.04,
                    0.58f * light, 0.38f * light, 0.20f * light);
                drawBox(tessellator, -0.36, -0.405, -0.045, -0.22, -0.325, 0.045,
                    0.42f * light, 0.24f * light, 0.12f * light);
                drawBox(tessellator, 0.22, -0.405, -0.045, 0.36, -0.325, 0.045,
                    0.42f * light, 0.24f * light, 0.12f * light);
            }
            tessellator.draw();
            GL11.glPopMatrix();
        } else {
            // Bare-hand / Better With Hands adaptive grip visuals aligned to rider orientation
            GripMode mode = (entity.passenger instanceof Player)
                ? ZiplineHandsCompat.getGripMode((Player) entity.passenger)
                : GripMode.BOTH_HANDS;

            GL11.glPushMatrix();
            GL11.glRotatef(-riderYaw, 0.0f, 1.0f, 0.0f);
            tessellator.startDrawingQuads();

            float skinR = 0.84f * light;
            float skinG = 0.65f * light;
            float skinB = 0.50f * light;
            float wrapR = 0.48f * light;
            float wrapG = 0.30f * light;
            float wrapB = 0.16f * light;

            if (mode == GripMode.BOTH_HANDS) {
                // Right hand (-X) & Left hand (+X) gripping cable
                drawBox(tessellator, -0.22, -0.06, -0.065, -0.06, 0.075, 0.065, skinR, skinG, skinB);
                drawBox(tessellator, -0.21, -0.15, -0.055, -0.08, -0.055, 0.055, wrapR, wrapG, wrapB);
                drawBox(tessellator, 0.06, -0.06, -0.065, 0.22, 0.075, 0.065, skinR, skinG, skinB);
                drawBox(tessellator, 0.08, -0.15, -0.055, 0.21, -0.055, 0.055, wrapR, wrapG, wrapB);
            } else if (mode == GripMode.LEFT_HAND) {
                // Only left hand (+X) is free to grip the cable
                drawBox(tessellator, 0.04, -0.065, -0.07, 0.22, 0.08, 0.07, skinR, skinG, skinB);
                drawBox(tessellator, 0.06, -0.16, -0.055, 0.20, -0.06, 0.055, wrapR, wrapG, wrapB);
            } else if (mode == GripMode.RIGHT_HAND) {
                // Only right hand (-X) is free to grip the cable
                drawBox(tessellator, -0.22, -0.065, -0.07, -0.04, 0.08, 0.07, skinR, skinG, skinB);
                drawBox(tessellator, -0.20, -0.16, -0.055, -0.06, -0.06, 0.055, wrapR, wrapG, wrapB);
            } else {
                // HEAD_GRIP: both hands hold items -> leather head/collar cradle harness on cable
                drawBox(tessellator, -0.08, -0.04, -0.09, 0.08, 0.11, 0.09,
                    0.46f * light, 0.50f * light, 0.56f * light);
                drawBox(tessellator, -0.04, -0.16, -0.04, 0.04, -0.04, 0.04,
                    0.42f * light, 0.24f * light, 0.12f * light);
                // Top strap & cheek/head cradle bars
                drawBox(tessellator, -0.26, -0.22, -0.06, 0.26, -0.15, 0.06,
                    0.50f * light, 0.30f * light, 0.15f * light);
                drawBox(tessellator, -0.26, -0.44, -0.05, -0.20, -0.20, 0.05,
                    0.38f * light, 0.22f * light, 0.11f * light);
                drawBox(tessellator, 0.20, -0.44, -0.05, 0.26, -0.20, 0.05,
                    0.38f * light, 0.22f * light, 0.11f * light);
            }

            tessellator.draw();
            GL11.glPopMatrix();
        }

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

    private static float lerpAngle(float prev, float curr, float partialTick) {
        float diff = (curr - prev) % 360.0f;
        if (diff >= 180.0f) {
            diff -= 360.0f;
        }
        if (diff < -180.0f) {
            diff += 360.0f;
        }
        return prev + diff * partialTick;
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
