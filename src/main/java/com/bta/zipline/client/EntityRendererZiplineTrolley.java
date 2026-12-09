package com.bta.zipline.client;

import com.bta.zipline.ZiplineConfig;
import com.bta.zipline.client.ZiplineHandsCompat.GripMode;
import com.bta.zipline.entity.EntityZiplineTrolley;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.RenderBlocks;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.core.entity.player.Player;
import net.minecraft.core.item.ItemStack;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class EntityRendererZiplineTrolley extends EntityRenderer<EntityZiplineTrolley> {
    private final RenderBlocks cargoRenderBlocks = new RenderBlocks();

    public EntityRendererZiplineTrolley() {
        this.shadowSize = 0.0f;
    }

    @Override
    public void render(Tessellator tessellator, EntityZiplineTrolley entity,
                       double x, double y, double z, float yaw, float partialTick) {
        if (entity == null) {
            return;
        }

        float canonicalYaw = entity.getCanonicalYawDeg();
        float canonicalPitch = entity.getCanonicalPitchDeg();
        float cableYaw = lerpAngle(entity.yRotO, entity.yRot, partialTick);
        float riderYaw = cableYaw;
        if (ZiplineConfig.rotatePulleyWithPlayer && entity.passenger != null) {
            riderYaw = lerpAngle(entity.passenger.yRotO, entity.passenger.yRot, partialTick);
        }

        boolean lightmapWasEnabled = LightmapHelper.isLightmapEnabled();
        int entityLm = (entity.world != null) ? entity.getLightmapCoord(partialTick) : LightmapHelper.getLightmapCoord(15, 15);
        float light = 1.0f;
        if (!lightmapWasEnabled && entity.world != null) {
            light = Math.max(0.22f, entity.world.getLightBrightness(
                (int) Math.floor(entity.x),
                (int) Math.floor(entity.y),
                (int) Math.floor(entity.z)
            ));
        }

        Player riderPlayer = (entity.passenger instanceof Player) ? (Player) entity.passenger : null;
        GripMode mode = (riderPlayer != null)
            ? ZiplineHandsCompat.getGripMode(riderPlayer, entity)
            : GripMode.BOTH_HANDS;
        float bodyYaw = (riderPlayer != null)
            ? lerpAngle(riderPlayer.yBodyRotO, riderPlayer.yBodyRot, partialTick)
            : riderYaw;

        boolean reinforced = entity.isReinforced();
        boolean doubleCarrier = entity.isDoubleCarrier();
        int carriedType = entity.getCarriedCargoType();
        ItemStack carriedStack = entity.getCarriedDisplayStack();
        boolean carrying = doubleCarrier && carriedType != 0 && carriedStack != null;
        double pitchRad = Math.toRadians(canonicalPitch);
        double dirSign = entity.isRiderOnRear() ? 1.0 : -1.0;
        double carriageShiftZ = doubleCarrier ? (dirSign * 0.34 * Math.cos(pitchRad)) : 0.0;
        double carriageShiftY = doubleCarrier ? (dirSign * 0.34 * Math.sin(pitchRad)) : 0.0;
        double beamBotY = doubleCarrier ? PulleyVisualHelper.getDoubleBeamBotY(canonicalPitch) : -0.31;
        double riderFrameOffsetY = doubleCarrier ? (carriageShiftY + (beamBotY + 0.31)) : 0.0;
        double cargoLocalZ = doubleCarrier ? (2.0 * carriageShiftZ) : 0.0;

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        GL11.glTranslated(x, y, z);

        if (lightmapWasEnabled) {
            LightmapHelper.setLightmapCoord(entityLm);
        }

        if (entity.isUsingPulley()) {
            // 1. Upper pulley wheel(s) & carriage bridge aligned along canonical cable & pitched with slope
            GL11.glPushMatrix();
            GL11.glRotatef(-canonicalYaw, 0.0f, 1.0f, 0.0f);
            if (doubleCarrier) {
                GL11.glTranslated(0.0, carriageShiftY, carriageShiftZ);
            }
            PulleyVisualHelper.drawCarriage(tessellator, reinforced, doubleCarrier, canonicalPitch, light, false, false);
            if (doubleCarrier) {
                tessellator.startDrawingQuads();
                PulleyVisualHelper.drawDoublePulleyLowerFrame(
                    tessellator, reinforced, canonicalPitch, light,
                    entity.isRiderOnRear(), !entity.isRiderOnRear()
                );
                tessellator.draw();
            }
            GL11.glPopMatrix();

            // 2. Overhead spreader / handle & straps/seat
            if (mode == GripMode.HEAD_GRIP) {
                boolean hasChestArmor = riderPlayer != null && riderPlayer.inventory != null && riderPlayer.inventory.armorInventory[2] != null;
                GL11.glPushMatrix();
                if (doubleCarrier) {
                    GL11.glTranslated(0.0, riderFrameOffsetY - 0.08, 0.0);
                }
                GL11.glRotatef(-bodyYaw, 0.0f, 1.0f, 0.0f);
                tessellator.startDrawingQuads();
                PulleyVisualHelper.drawHeadGripSeat(tessellator, reinforced, doubleCarrier, hasChestArmor, light);
                tessellator.draw();
                GL11.glPopMatrix();
            } else {
                GL11.glPushMatrix();
                if (doubleCarrier) {
                    GL11.glTranslated(0.0, riderFrameOffsetY - 0.08, 0.0);
                    GL11.glRotatef(-canonicalYaw, 0.0f, 1.0f, 0.0f);
                } else {
                    GL11.glRotatef(-riderYaw, 0.0f, 1.0f, 0.0f);
                }
                tessellator.startDrawingQuads();
                drawStandardHandlebar(tessellator, reinforced, doubleCarrier, light);
                if (ZiplineConfig.showRiderHands) {
                    drawHandlebarHands(tessellator, mode, light);
                }
                tessellator.draw();
                GL11.glPopMatrix();
            }
        } else {
            // Bare-hand riding
            if (mode == GripMode.HEAD_GRIP) {
                boolean hasChestArmor = riderPlayer != null && riderPlayer.inventory != null && riderPlayer.inventory.armorInventory[2] != null;
                GL11.glPushMatrix();
                GL11.glRotatef(-cableYaw, 0.0f, 1.0f, 0.0f);
                tessellator.startDrawingQuads();
                PulleyVisualHelper.drawBox(tessellator, -0.08, -0.05, -0.095, 0.08, 0.11, 0.095,
                    0.46f * light, 0.50f * light, 0.56f * light);
                tessellator.draw();
                GL11.glPopMatrix();

                GL11.glPushMatrix();
                GL11.glRotatef(-bodyYaw, 0.0f, 1.0f, 0.0f);
                tessellator.startDrawingQuads();
                PulleyVisualHelper.drawHeadGripSeat(tessellator, false, false, hasChestArmor, light);
                tessellator.draw();
                GL11.glPopMatrix();
            } else if (ZiplineConfig.showRiderHands) {
                GL11.glPushMatrix();
                GL11.glRotatef(-riderYaw, 0.0f, 1.0f, 0.0f);
                tessellator.startDrawingQuads();
                drawBareHandWraps(tessellator, mode, light);
                tessellator.draw();
                GL11.glPopMatrix();
            }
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

        // 3. Render carried cargo (item or chest) on the 2nd hook of a Double Pulley
        if (carrying) {
            GL11.glPushMatrix();
            GL11.glTranslated(x, y + riderFrameOffsetY, z);
            EntityRendererZiplineCargo.renderCarriedSlot(
                tessellator, this.cargoRenderBlocks, entity,
                carriedType, carriedStack, entity.isCarried3D(), reinforced,
                cargoLocalZ, canonicalYaw, light, lightmapWasEnabled, entityLm, partialTick
            );
            GL11.glPopMatrix();
        }
    }

    private static void drawStandardHandlebar(Tessellator tessellator, boolean reinforced, boolean doubleCarrier, float light) {
        double stemTopY = doubleCarrier ? -0.19 : -0.06;
        if (reinforced) {
            PulleyVisualHelper.drawBox(tessellator, -0.032, -0.224, -0.032, 0.032, stemTopY, 0.032,
                0.26f * light, 0.29f * light, 0.34f * light);
            if (!doubleCarrier) {
                PulleyVisualHelper.drawBox(tessellator, -0.055, -0.10, -0.055, 0.055, -0.05, 0.055,
                    0.88f * light, 0.70f * light, 0.22f * light);
            } else {
                PulleyVisualHelper.drawBox(tessellator, -0.048, -0.228, -0.048, 0.048, -0.185, 0.048,
                    0.88f * light, 0.70f * light, 0.22f * light);
            }
            PulleyVisualHelper.drawBox(tessellator, -0.342, -0.295, -0.040, 0.342, -0.225, 0.040,
                0.34f * light, 0.37f * light, 0.43f * light);
            PulleyVisualHelper.drawBox(tessellator, -0.338, -0.298, -0.044, -0.204, -0.222, 0.044,
                0.32f * light, 0.17f * light, 0.09f * light);
            PulleyVisualHelper.drawBox(tessellator, 0.204, -0.298, -0.044, 0.338, -0.222, 0.044,
                0.32f * light, 0.17f * light, 0.09f * light);
            PulleyVisualHelper.drawBox(tessellator, -0.382, -0.305, -0.048, -0.344, -0.215, 0.048,
                0.88f * light, 0.70f * light, 0.22f * light);
            PulleyVisualHelper.drawBox(tessellator, 0.344, -0.305, -0.048, 0.382, -0.215, 0.048,
                0.88f * light, 0.70f * light, 0.22f * light);
        } else {
            PulleyVisualHelper.drawBox(tessellator, -0.030, -0.224, -0.030, 0.030, stemTopY, 0.030,
                0.46f * light, 0.50f * light, 0.56f * light);
            PulleyVisualHelper.drawBox(tessellator, -0.350, -0.295, -0.040, 0.350, -0.225, 0.040,
                0.58f * light, 0.38f * light, 0.20f * light);
            PulleyVisualHelper.drawBox(tessellator, -0.360, -0.298, -0.044, -0.206, -0.222, 0.044,
                0.42f * light, 0.24f * light, 0.12f * light);
            PulleyVisualHelper.drawBox(tessellator, 0.206, -0.298, -0.044, 0.360, -0.222, 0.044,
                0.42f * light, 0.24f * light, 0.12f * light);
        }
    }

    private static void drawHandlebarHands(Tessellator tessellator, GripMode mode, float light) {
        float skinR = 0.84f * light;
        float skinG = 0.65f * light;
        float skinB = 0.50f * light;
        float cuffR = 0.44f * light;
        float cuffG = 0.26f * light;
        float cuffB = 0.14f * light;
        if (mode == GripMode.BOTH_HANDS || mode == GripMode.RIGHT_HAND) {
            PulleyVisualHelper.drawBox(tessellator, -0.332, -0.315, -0.058, -0.192, -0.205, 0.058, skinR, skinG, skinB);
            PulleyVisualHelper.drawBox(tessellator, -0.310, -0.395, -0.050, -0.220, -0.316, 0.050, cuffR, cuffG, cuffB);
        }
        if (mode == GripMode.BOTH_HANDS || mode == GripMode.LEFT_HAND) {
            PulleyVisualHelper.drawBox(tessellator, 0.192, -0.315, -0.058, 0.332, -0.205, 0.058, skinR, skinG, skinB);
            PulleyVisualHelper.drawBox(tessellator, 0.220, -0.395, -0.050, 0.310, -0.316, 0.050, cuffR, cuffG, cuffB);
        }
    }

    private static void drawBareHandWraps(Tessellator tessellator, GripMode mode, float light) {
        float skinR = 0.84f * light;
        float skinG = 0.65f * light;
        float skinB = 0.50f * light;
        float wrapR = 0.48f * light;
        float wrapG = 0.30f * light;
        float wrapB = 0.16f * light;

        if (mode == GripMode.BOTH_HANDS) {
            PulleyVisualHelper.drawBox(tessellator, -0.19, -0.06, -0.065, -0.015, 0.075, 0.065, skinR, skinG, skinB);
            PulleyVisualHelper.drawBox(tessellator, -0.18, -0.15, -0.055, -0.03, -0.055, 0.055, wrapR, wrapG, wrapB);
            PulleyVisualHelper.drawBox(tessellator, 0.015, -0.06, -0.065, 0.19, 0.075, 0.065, skinR, skinG, skinB);
            PulleyVisualHelper.drawBox(tessellator, 0.03, -0.15, -0.055, 0.18, -0.055, 0.055, wrapR, wrapG, wrapB);
        } else if (mode == GripMode.LEFT_HAND) {
            PulleyVisualHelper.drawBox(tessellator, 0.015, -0.065, -0.07, 0.19, 0.08, 0.07, skinR, skinG, skinB);
            PulleyVisualHelper.drawBox(tessellator, 0.03, -0.16, -0.055, 0.175, -0.06, 0.055, wrapR, wrapG, wrapB);
        } else {
            PulleyVisualHelper.drawBox(tessellator, -0.19, -0.065, -0.07, -0.015, 0.08, 0.07, skinR, skinG, skinB);
            PulleyVisualHelper.drawBox(tessellator, -0.175, -0.16, -0.055, -0.03, -0.06, 0.055, wrapR, wrapG, wrapB);
        }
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
}
