package com.bta.zipline.client;

import com.bta.zipline.ZiplineMath;
import com.bta.zipline.block.TileEntityZiplineAnchor;
import com.bta.zipline.block.TileEntityZiplineAnchor.AnchorLink;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.LightmapHelper;
import net.minecraft.client.render.camera.ICamera;
import net.minecraft.client.render.tessellator.Tessellator;
import net.minecraft.client.render.tileentity.TileEntityRenderer;
import net.minecraft.core.world.World;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public class TileEntityRendererZiplineAnchor extends TileEntityRenderer<TileEntityZiplineAnchor> {

    @Override
    public boolean isVisible(TileEntityZiplineAnchor te, ICamera camera, float partialTick) {
        return te != null && te.hasAnyLinks();
    }

    @Override
    public void doRender(Tessellator tessellator, TileEntityZiplineAnchor te,
                         double x, double y, double z, float partialTick) {
        if (te == null || !te.hasAnyLinks() || te.worldObj == null) {
            return;
        }
        World world = te.worldObj;

        GL11.glPushMatrix();
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_CURRENT_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE);

        boolean lightmapWasEnabled = LightmapHelper.isLightmapEnabled();
        if (lightmapWasEnabled) {
            LightmapHelper.setLightmapCoord(LightmapHelper.getLightmapCoord(15, 15));
        }

        double halfWidth = 0.032;

        for (AnchorLink link : te.getLinks()) {
            int ox = link.x;
            int oy = link.y;
            int oz = link.z;

            // Canonical draw check so each cable is drawn once when both anchors are within render range
            double odx = x + (ox - te.x) + 0.5;
            double ody = y + (oy - te.y) + 0.5;
            double odz = z + (oz - te.z) + 0.5;
            double otherDistSq = odx * odx + ody * ody + odz * odz;
            if (world.isBlockLoaded(ox, oy, oz) && otherDistSq <= 4000.0
                    && comparePos(te.x, te.y, te.z, ox, oy, oz) > 0) {
                continue;
            }

            int slotA = te.getEffectiveSlot(link);
            int slotB = te.getPartnerSlot(ox, oy, oz, te.x, te.y, te.z);
            double[] a = ZiplineMath.attachPoint(world, te.x, te.y, te.z, slotA);
            double[] b = ZiplineMath.attachPoint(world, ox, oy, oz, slotB);

            double ax = a[0], ay = a[1], az = a[2];
            double bx = b[0], by = b[1], bz = b[2];

            double dx = bx - ax;
            double dyBase = by - ay;
            double dz = bz - az;
            double dist = Math.sqrt(dx * dx + dyBase * dyBase + dz * dz);
            double sag = ZiplineMath.getSag(dist, link.tension);

            // Distance-based LOD using camera-relative cable midpoint
            double midCamX = x + (ax + bx) * 0.5 - te.x;
            double midCamY = y + (ay + by) * 0.5 - te.y;
            double midCamZ = z + (az + bz) * 0.5 - te.z;
            double midCamDistSq = midCamX * midCamX + midCamY * midCamY + midCamZ * midCamZ;
            int segments = midCamDistSq > (28.0 * 28.0)
                ? Math.max(8, Math.min(28, (int) Math.ceil(dist * 0.42)))
                : Math.max(10, Math.min(44, (int) Math.ceil(dist * 0.72)));

            double invSeg = 1.0 / segments;
            double baseRx = x - te.x;
            double baseRy = y - te.y;
            double baseRz = z - te.z;

            // Slight visual tint for higher-tension steel cables vs slacker hemp cables
            float rBase = link.tension >= ZiplineMath.TENSION_TAUT ? 0.54f : 0.52f;
            float gBase = link.tension >= ZiplineMath.TENSION_TAUT ? 0.48f : 0.42f;
            float bBase = link.tension >= ZiplineMath.TENSION_TAUT ? 0.36f : 0.27f;

            tessellator.startDrawingQuads();
            for (int i = 0; i < segments; i++) {
                double t0 = i * invSeg;
                double t1 = (i + 1) * invSeg;
                double tm = (t0 + t1) * 0.5;

                double p0x = ax + dx * t0;
                double p0y = ay + dyBase * t0 - 4.0 * sag * t0 * (1.0 - t0);
                double p0z = az + dz * t0;

                double p1x = ax + dx * t1;
                double p1y = ay + dyBase * t1 - 4.0 * sag * t1 * (1.0 - t1);
                double p1z = az + dz * t1;

                double rx0 = baseRx + p0x;
                double ry0 = baseRy + p0y;
                double rz0 = baseRz + p0z;
                double rx1 = baseRx + p1x;
                double ry1 = baseRy + p1y;
                double rz1 = baseRz + p1z;

                // Scalar tangent without heap allocations
                double tanY = dyBase - 4.0 * sag * (1.0 - 2.0 * tm);
                double tanLen = Math.sqrt(dx * dx + tanY * tanY + dz * dz);
                double tx = tanLen > 1.0e-6 ? dx / tanLen : 1.0;
                double ty = tanLen > 1.0e-6 ? tanY / tanLen : 0.0;
                double tz = tanLen > 1.0e-6 ? dz / tanLen : 0.0;

                double sideX = -tz;
                double sideZ = tx;
                double sideLen = Math.sqrt(sideX * sideX + sideZ * sideZ);
                if (sideLen < 1.0e-5) {
                    sideX = 1.0;
                    sideZ = 0.0;
                } else {
                    sideX /= sideLen;
                    sideZ /= sideLen;
                }

                double upX = -sideZ * ty;
                double upY = sideZ * tx - sideX * tz;
                double upZ = sideX * ty;
                double upLen = Math.sqrt(upX * upX + upY * upY + upZ * upZ);
                if (upLen < 1.0e-5) {
                    upX = 0.0;
                    upY = 1.0;
                    upZ = 0.0;
                } else {
                    upX /= upLen;
                    upY /= upLen;
                    upZ /= upLen;
                }

                double sx = sideX * halfWidth;
                double sz = sideZ * halfWidth;
                double ux = upX * halfWidth;
                double uy = upY * halfWidth;
                double uz = upZ * halfWidth;

                float light = world.getLightBrightness(
                    (int) Math.floor((p0x + p1x) * 0.5),
                    (int) Math.floor((p0y + p1y) * 0.5),
                    (int) Math.floor((p0z + p1z) * 0.5)
                );
                float shade = Math.max(0.18f, light);
                float altScale = (i & 1) == 0 ? 1.0f : 0.77f;
                float r = rBase * altScale * shade;
                float crG = gBase * altScale * shade;
                float crB = bBase * altScale * shade;

                // Top face
                tessellator.setColorOpaque_F(r, crG, crB);
                tessellator.addVertex(rx0 - sx + ux, ry0 + uy, rz0 - sz + uz);
                tessellator.addVertex(rx0 + sx + ux, ry0 + uy, rz0 + sz + uz);
                tessellator.addVertex(rx1 + sx + ux, ry1 + uy, rz1 + sz + uz);
                tessellator.addVertex(rx1 - sx + ux, ry1 + uy, rz1 - sz + uz);

                // Bottom face
                tessellator.setColorOpaque_F(r * 0.72f, crG * 0.72f, crB * 0.72f);
                tessellator.addVertex(rx0 - sx - ux, ry0 - uy, rz0 - sz - uz);
                tessellator.addVertex(rx1 - sx - ux, ry1 - uy, rz1 - sz - uz);
                tessellator.addVertex(rx1 + sx - ux, ry1 - uy, rz1 + sz - uz);
                tessellator.addVertex(rx0 + sx - ux, ry0 - uy, rz0 + sz - uz);

                // Side 1
                tessellator.setColorOpaque_F(r * 0.86f, crG * 0.86f, crB * 0.86f);
                tessellator.addVertex(rx0 + sx + ux, ry0 + uy, rz0 + sz + uz);
                tessellator.addVertex(rx0 + sx - ux, ry0 - uy, rz0 + sz - uz);
                tessellator.addVertex(rx1 + sx - ux, ry1 - uy, rz1 + sz - uz);
                tessellator.addVertex(rx1 + sx + ux, ry1 + uy, rz1 + sz + uz);

                // Side 2
                tessellator.setColorOpaque_F(r * 0.86f, crG * 0.86f, crB * 0.86f);
                tessellator.addVertex(rx0 - sx - ux, ry0 - uy, rz0 - sz - uz);
                tessellator.addVertex(rx0 - sx + ux, ry0 + uy, rz0 - sz + uz);
                tessellator.addVertex(rx1 - sx + ux, ry1 + uy, rz1 - sz + uz);
                tessellator.addVertex(rx1 - sx - ux, ry1 - uy, rz1 - sz - uz);
            }
            tessellator.draw();
        }

        if (lightmapWasEnabled) {
            LightmapHelper.setLightmapCoord(world.getLightmapCoord(te.x, te.y, te.z, 0));
        }

        GL11.glColor4f(1.0f, 1.0f, 1.0f, 1.0f);
        GL11.glPopAttrib();
        GL11.glPopMatrix();
    }

    private static int comparePos(int ax, int ay, int az, int bx, int by, int bz) {
        if (ax != bx) return Integer.compare(ax, bx);
        if (ay != by) return Integer.compare(ay, by);
        return Integer.compare(az, bz);
    }
}
