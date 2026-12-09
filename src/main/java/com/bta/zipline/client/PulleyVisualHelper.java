package com.bta.zipline.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.tessellator.Tessellator;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public final class PulleyVisualHelper {
    private PulleyVisualHelper() {
    }

    public static void drawCarriage(Tessellator tessellator,
                                    boolean reinforced,
                                    boolean doubleCarrier,
                                    float cablePitchDeg,
                                    float light,
                                    boolean drawDoubleStems,
                                    boolean drawConnectingBarBetweenHooks) {
        double pitchRad = Math.toRadians(cablePitchDeg);
        float shellR = reinforced ? 0.28f * light : 0.60f * light;
        float shellG = reinforced ? 0.31f * light : 0.64f * light;
        float shellB = reinforced ? 0.36f * light : 0.70f * light;
        float trimR = reinforced ? 0.90f * light : 0.42f * light;
        float trimG = reinforced ? 0.72f * light : 0.46f * light;
        float trimB = reinforced ? 0.22f * light : 0.52f * light;

        // Twin or single wheel assemblies follow the cable slope
        GL11.glPushMatrix();
        if (Math.abs(cablePitchDeg) > 0.05f) {
            GL11.glRotatef(-cablePitchDeg, 1.0f, 0.0f, 0.0f);
        }
        tessellator.startDrawingQuads();
        if (doubleCarrier) {
            // Front (+0.34) & rear (-0.34) wheel housings
            drawWheelUnit(tessellator, 0.34, reinforced, shellR, shellG, shellB, trimR, trimG, trimB);
            drawWheelUnit(tessellator, -0.34, reinforced, shellR, shellG, shellB, trimR, trimG, trimB);
            // Upper connecting carriage bridge rail
            drawBox(tessellator, -0.052, 0.08, -0.36, 0.052, 0.165, 0.36,
                trimR * 0.85f, trimG * 0.85f, trimB * 0.85f);
            if (reinforced) {
                // Gold inlay strip along bridge + end rivets
                drawBox(tessellator, -0.028, 0.14, -0.34, 0.028, 0.175, 0.34,
                    0.90f * light, 0.72f * light, 0.22f * light);
            }
        } else {
            drawWheelUnit(tessellator, 0.0, reinforced, shellR, shellG, shellB, trimR, trimG, trimB);
        }
        tessellator.draw();
        GL11.glPopMatrix();

        // Gravity-plumb connecting stems & lower beam on double carrier
        if (doubleCarrier && drawDoubleStems) {
            tessellator.startDrawingQuads();
            drawDoublePulleyLowerFrame(tessellator, reinforced, cablePitchDeg, light, false, false);
            tessellator.draw();
        }
    }

    public static double getDoubleBeamBotY(float cablePitchDeg) {
        double pitchRad = Math.toRadians(cablePitchDeg);
        double minWheelY = -0.34 * Math.abs(Math.sin(pitchRad));
        double beamTopY = Math.min(-0.25, minWheelY - 0.10);
        return beamTopY - 0.06;
    }

    public static void drawDoublePulleyLowerFrame(Tessellator tessellator,
                                                  boolean reinforced,
                                                  float cablePitchDeg,
                                                  float light,
                                                  boolean drawFrontCrossbar,
                                                  boolean drawRearCrossbar) {
        double pitchRad = Math.toRadians(cablePitchDeg);
        double zSpan = 0.34 * Math.cos(pitchRad);
        double frontTopY = -0.04 + 0.34 * Math.sin(pitchRad);
        double rearTopY = -0.04 - 0.34 * Math.sin(pitchRad);
        double beamBotY = getDoubleBeamBotY(cablePitchDeg);
        double beamTopY = beamBotY + 0.06;

        float stemR = reinforced ? 0.28f * light : 0.44f * light;
        float stemG = reinforced ? 0.31f * light : 0.48f * light;
        float stemB = reinforced ? 0.36f * light : 0.54f * light;
        float barR = reinforced ? 0.88f * light : 0.56f * light;
        float barG = reinforced ? 0.70f * light : 0.38f * light;
        float barB = reinforced ? 0.22f * light : 0.22f * light;

        // Vertical stems (aligned cleanly with pitched wheel centers in XZ/Y)
        drawBox(tessellator, -0.028, beamBotY + 0.01, zSpan - 0.028, 0.028, Math.max(beamTopY + 0.02, frontTopY + 0.03), zSpan + 0.028, stemR, stemG, stemB);
        drawBox(tessellator, -0.028, beamBotY + 0.01, -zSpan - 0.028, 0.028, Math.max(beamTopY + 0.02, rearTopY + 0.03), -zSpan + 0.028, stemR, stemG, stemB);
        // Horizontal lower connecting bar (always dark steel on reinforced, never gold)
        drawBox(tessellator, -0.030, beamBotY, -zSpan - 0.028, 0.030, beamTopY, zSpan + 0.028, stemR, stemG, stemB);

        if (drawFrontCrossbar) {
            drawBox(tessellator, -0.145, beamBotY - 0.05, zSpan - 0.04, 0.145, beamBotY + 0.005, zSpan + 0.04, barR, barG, barB);
        }
        if (drawRearCrossbar) {
            drawBox(tessellator, -0.145, beamBotY - 0.05, -zSpan - 0.04, 0.145, beamBotY + 0.005, -zSpan + 0.04, barR, barG, barB);
        }
    }

    private static void drawWheelUnit(Tessellator tessellator, double zCenter, boolean reinforced,
                                      float shellR, float shellG, float shellB,
                                      float trimR, float trimG, float trimB) {
        drawBox(tessellator, -0.085, -0.06, zCenter - 0.105, 0.085, 0.16, zCenter + 0.105,
            shellR, shellG, shellB);
        if (reinforced) {
            drawBox(tessellator, -0.095, -0.02, zCenter - 0.065, 0.095, 0.12, zCenter + 0.065,
                trimR, trimG, trimB);
        } else {
            drawBox(tessellator, -0.090, -0.015, zCenter - 0.060, 0.090, 0.115, zCenter + 0.060,
                trimR, trimG, trimB);
        }
    }

    public static void drawHeadGripSeat(Tessellator tessellator,
                                        boolean reinforced,
                                        boolean doubleCarrier,
                                        boolean hasChestArmor,
                                        float light) {
        double padZ = hasChestArmor ? 0.185 : 0.132;
        double padX = hasChestArmor ? 0.29 : 0.252;

        float steelR = 0.26f * light;
        float steelG = 0.29f * light;
        float steelB = 0.34f * light;
        float ironR = 0.44f * light;
        float ironG = 0.48f * light;
        float ironB = 0.54f * light;
        float goldR = 0.88f * light;
        float goldG = 0.70f * light;
        float goldB = 0.22f * light;
        float leatherR = 0.48f * light;
        float leatherG = 0.28f * light;
        float leatherB = 0.14f * light;
        float darkR = 0.32f * light;
        float darkG = 0.18f * light;
        float darkB = 0.09f * light;
        float cushionR = reinforced ? 0.56f * light : 0.44f * light;
        float cushionG = reinforced ? 0.16f * light : 0.26f * light;
        float cushionB = reinforced ? 0.16f * light : 0.12f * light;

        float frameR = reinforced ? steelR : ironR;
        float frameG = reinforced ? steelG : ironG;
        float frameB = reinforced ? steelB : ironB;

        // Vertical swivel link from pulley down to overhead spreader bar
        drawBox(tessellator, -0.032, -0.18, -0.032, 0.032, -0.04, 0.032, frameR, frameG, frameB);
        if (reinforced) {
            drawBox(tessellator, -0.052, -0.095, -0.052, 0.052, -0.045, 0.052, goldR, goldG, goldB);
        }

        // Overhead spreader bar & endcaps
        double barHalf = doubleCarrier ? 0.40 : 0.36;
        drawBox(tessellator, -barHalf, -0.225, -0.038, barHalf, -0.16, 0.038,
            reinforced ? frameR : leatherR, reinforced ? frameG : leatherG, reinforced ? frameB : leatherB);
        drawBox(tessellator, -barHalf - 0.025, -0.23, -0.044, -barHalf + 0.03, -0.155, 0.044,
            reinforced ? goldR : ironR, reinforced ? goldG : ironG, reinforced ? goldB : ironB);
        drawBox(tessellator, barHalf - 0.03, -0.23, -0.044, barHalf + 0.025, -0.155, 0.044,
            reinforced ? goldR : ironR, reinforced ? goldG : ironG, reinforced ? goldB : ironB);

        // Side suspension straps or rigid struts down to seat/shoulders
        double strapXIn = barHalf - 0.035;
        double strapXOut = barHalf + 0.01;
        double strapLowY = doubleCarrier ? -1.48 : -0.79;
        if (reinforced) {
            drawBox(tessellator, -strapXOut, strapLowY, -0.034, -strapXIn, -0.21, 0.034, steelR, steelG, steelB);
            drawBox(tessellator, strapXIn, strapLowY, -0.034, strapXOut, -0.21, 0.034, steelR, steelG, steelB);
        } else {
            drawBox(tessellator, -strapXOut, strapLowY, -0.032, -strapXIn, -0.21, 0.032, leatherR, leatherG, leatherB);
            drawBox(tessellator, strapXIn, strapLowY, -0.032, strapXOut, -0.21, 0.032, leatherR, leatherG, leatherB);
        }

        if (doubleCarrier) {
            // Double Pulley features a real suspended swing seat + backrest bar + lap restraint!
            drawBox(tessellator, -strapXOut - 0.01, -1.56, -0.20, strapXOut + 0.01, -1.46, 0.16,
                darkR, darkG, darkB);
            drawBox(tessellator, -strapXIn + 0.01, -1.48, -0.16, strapXIn - 0.01, -1.43, 0.13,
                cushionR, cushionG, cushionB);
            // Backrest bar behind rider torso
            drawBox(tessellator, -strapXIn, -1.24, -padZ - 0.055, strapXIn, -1.16, -padZ - 0.01,
                reinforced ? steelR : leatherR, reinforced ? steelG : leatherG, reinforced ? steelB : leatherB);
            if (reinforced) {
                drawBox(tessellator, -strapXOut - 0.015, -1.565, -0.205, strapXOut + 0.015, -1.515, 0.165,
                    goldR, goldG, goldB);
                drawBox(tessellator, -0.06, -1.25, -padZ - 0.06, 0.06, -1.15, -padZ - 0.005,
                    goldR, goldG, goldB);
            }
        } else {
            // Single Pulley compact climbing harness with shoulder saddles & buckled chest strap
            drawBox(tessellator, -strapXOut, -0.82, -0.04, -0.18, -0.765, 0.04, frameR, frameG, frameB);
            drawBox(tessellator, 0.18, -0.82, -0.04, strapXOut, -0.765, 0.04, frameR, frameG, frameB);
            drawBox(tessellator, -0.25, -0.825, -padZ, -0.14, -0.77, padZ, leatherR, leatherG, leatherB);
            drawBox(tessellator, 0.14, -0.825, -padZ, 0.25, -0.77, padZ, leatherR, leatherG, leatherB);

            drawBox(tessellator, -0.22, -1.16, padZ - 0.02, -0.14, -0.79, padZ + 0.015, leatherR, leatherG, leatherB);
            drawBox(tessellator, 0.14, -1.16, padZ - 0.02, 0.22, -0.79, padZ + 0.015, leatherR, leatherG, leatherB);
            drawBox(tessellator, -0.22, -1.16, -padZ - 0.015, -0.14, -0.79, -padZ + 0.02, darkR, darkG, darkB);
            drawBox(tessellator, 0.14, -1.16, -padZ - 0.015, 0.22, -0.79, -padZ + 0.02, darkR, darkG, darkB);

            drawBox(tessellator, -padX, -1.18, -padZ - 0.02, padX, -1.10, padZ + 0.02,
                reinforced ? steelR : darkR, reinforced ? steelG : darkG, reinforced ? steelB : darkB);
            drawBox(tessellator, -0.055, -1.19, padZ, 0.055, -1.09, padZ + 0.028,
                reinforced ? goldR : ironR, reinforced ? goldG : ironG, reinforced ? goldB : ironB);
        }
    }

    public static void drawBox(Tessellator tessellator,
                               double minX, double minY, double minZ,
                               double maxX, double maxY, double maxZ,
                               float r, float g, float b) {
        // Top (+Y)
        tessellator.setColorOpaque_F(r, g, b);
        tessellator.addVertex(minX, maxY, minZ);
        tessellator.addVertex(minX, maxY, maxZ);
        tessellator.addVertex(maxX, maxY, maxZ);
        tessellator.addVertex(maxX, maxY, minZ);

        // Bottom (-Y)
        tessellator.setColorOpaque_F(r * 0.72f, g * 0.72f, b * 0.72f);
        tessellator.addVertex(minX, minY, minZ);
        tessellator.addVertex(maxX, minY, minZ);
        tessellator.addVertex(maxX, minY, maxZ);
        tessellator.addVertex(minX, minY, maxZ);

        // North (-Z)
        tessellator.setColorOpaque_F(r * 0.85f, g * 0.85f, b * 0.85f);
        tessellator.addVertex(minX, minY, minZ);
        tessellator.addVertex(minX, maxY, minZ);
        tessellator.addVertex(maxX, maxY, minZ);
        tessellator.addVertex(maxX, minY, minZ);

        // South (+Z)
        tessellator.setColorOpaque_F(r * 0.85f, g * 0.85f, b * 0.85f);
        tessellator.addVertex(minX, minY, maxZ);
        tessellator.addVertex(maxX, minY, maxZ);
        tessellator.addVertex(maxX, maxY, maxZ);
        tessellator.addVertex(minX, maxY, maxZ);

        // West (-X)
        tessellator.setColorOpaque_F(r * 0.90f, g * 0.90f, b * 0.90f);
        tessellator.addVertex(minX, minY, minZ);
        tessellator.addVertex(minX, minY, maxZ);
        tessellator.addVertex(minX, maxY, maxZ);
        tessellator.addVertex(minX, maxY, minZ);

        // East (+X)
        tessellator.setColorOpaque_F(r * 0.90f, g * 0.90f, b * 0.90f);
        tessellator.addVertex(maxX, minY, minZ);
        tessellator.addVertex(maxX, maxY, minZ);
        tessellator.addVertex(maxX, maxY, maxZ);
        tessellator.addVertex(maxX, minY, maxZ);
    }
}
