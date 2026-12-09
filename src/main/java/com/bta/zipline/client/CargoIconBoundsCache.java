package com.bta.zipline.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.texture.stitcher.IconCoordinate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

@Environment(EnvType.CLIENT)
public final class CargoIconBoundsCache {
    public static final class SpriteMetrics {
        public final float topEmpty;
        public final float bottomEmpty;
        public final float topAnchorX;
        public final float bottomAnchorX;
        public final float centerMassX;
        public final float centerMassY;
        public final boolean splitTop;
        public final boolean splitBottom;
        public final boolean diagonalRod;

        public SpriteMetrics(float topEmpty, float bottomEmpty,
                             float topAnchorX, float bottomAnchorX,
                             float centerMassX, float centerMassY,
                             boolean splitTop, boolean splitBottom, boolean diagonalRod) {
            this.topEmpty = topEmpty;
            this.bottomEmpty = bottomEmpty;
            this.topAnchorX = topAnchorX;
            this.bottomAnchorX = bottomAnchorX;
            this.centerMassX = centerMassX;
            this.centerMassY = centerMassY;
            this.splitTop = splitTop;
            this.splitBottom = splitBottom;
            this.diagonalRod = diagonalRod;
        }
    }

    private static final SpriteMetrics DEFAULT_METRICS = new SpriteMetrics(
        0.0f, 0.0f, 0.5f, 0.5f, 0.5f, 0.5f, false, false, false
    );
    private static final Map<String, SpriteMetrics> CACHE = new HashMap<>();
    private static Object cachedAtlasRef = null;

    private CargoIconBoundsCache() {
    }

    public static SpriteMetrics getMetrics(IconCoordinate icon) {
        if (icon == null) {
            return DEFAULT_METRICS;
        }
        if (icon.parentAtlas != null && icon.parentAtlas.atlas != null && icon.parentAtlas.atlas != cachedAtlasRef) {
            CACHE.clear();
            cachedAtlasRef = icon.parentAtlas.atlas;
        }
        String key = icon.namespaceId != null ? icon.namespaceId.toString() : String.valueOf(icon);
        SpriteMetrics cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        SpriteMetrics computed = compute(icon);
        CACHE.put(key, computed);
        return computed;
    }

    private static SpriteMetrics compute(IconCoordinate icon) {
        try {
            BufferedImage img = icon.getImageStorage();
            int startX = 0;
            int startY = 0;
            int w = 0;
            int h = 0;
            if (img != null) {
                w = img.getWidth();
                h = img.getHeight();
            } else if (icon.parentAtlas != null && icon.parentAtlas.atlas != null && icon.width > 0 && icon.height > 0) {
                img = icon.parentAtlas.atlas;
                startX = Math.max(0, icon.iconX);
                startY = Math.max(0, icon.iconY);
                w = Math.min(icon.width, img.getWidth() - startX);
                h = Math.min(icon.height, img.getHeight() - startY);
            } else if (icon.getImageSource() != null) {
                Minecraft mc = Minecraft.getMinecraft();
                if (mc != null && mc.texturePackList != null) {
                    try (InputStream in = mc.texturePackList.getResourceAsStream(icon.getImageSource())) {
                        if (in != null) {
                            img = ImageIO.read(in);
                            if (img != null) {
                                w = img.getWidth();
                                h = img.getHeight();
                            }
                        }
                    }
                }
            }

            if (img == null || w <= 0 || h <= 0) {
                return DEFAULT_METRICS;
            }

            boolean[][] opaque = new boolean[h][w];
            int minY = h;
            int maxY = -1;
            int minX = w;
            int maxX = -1;
            double sumX = 0.0;
            double sumY = 0.0;
            int count = 0;

            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(startX + x, startY + y);
                    int alpha = (argb >>> 24) & 0xFF;
                    if (alpha > 20) {
                        opaque[y][x] = true;
                        if (y < minY) minY = y;
                        if (y > maxY) maxY = y;
                        if (x < minX) minX = x;
                        if (x > maxX) maxX = x;
                        sumX += (x + 0.5) / w;
                        sumY += (y + 0.5) / h;
                        count++;
                    }
                }
            }
            if (maxY < minY || count == 0) {
                return DEFAULT_METRICS;
            }

            float topEmpty = Math.min(0.48f, Math.max(0.0f, minY / (float) h));
            float bottomEmpty = Math.min(0.48f, Math.max(0.0f, (h - 1 - maxY) / (float) h));
            float centerMassX = (float) (sumX / count);
            float centerMassY = (float) (sumY / count);

            float topAnchorX = computeEdgeAnchorX(opaque, w, h, minY, Math.min(h - 1, minY + 1));
            float bottomAnchorX = computeEdgeAnchorX(opaque, w, h, Math.max(0, maxY - 1), maxY);
            boolean splitTop = hasSplitGap(opaque, w, minY, Math.min(h - 1, minY + 2));
            boolean splitBottom = hasSplitGap(opaque, w, Math.max(0, maxY - 2), maxY);

            // Detect diagonal rod-shaped sprites (diagonal pixel band across both axes)
            int diagAntiCount = 0;
            int diagMainCount = 0;
            int band = Math.max(2, Math.round(Math.max(w, h) * 0.14f));
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    if (!opaque[y][x]) continue;
                    if (Math.abs(x - (w - 1 - y)) <= band) diagAntiCount++;
                    if (Math.abs(x - y) <= band) diagMainCount++;
                }
            }
            float spanX = (maxX - minX + 1) / (float) w;
            float spanY = (maxY - minY + 1) / (float) h;
            boolean diagonalRod = count >= 8 && spanX >= 0.50f && spanY >= 0.50f
                && Math.max(diagAntiCount, diagMainCount) / (float) count >= 0.72f
                && (count / (float) (w * h)) <= 0.36f;

            return new SpriteMetrics(
                topEmpty, bottomEmpty,
                topAnchorX, bottomAnchorX,
                centerMassX, centerMassY,
                splitTop, splitBottom, diagonalRod
            );
        } catch (Throwable ignored) {
            return DEFAULT_METRICS;
        }
    }

    private static float computeEdgeAnchorX(boolean[][] opaque, int w, int h, int rowStart, int rowEnd) {
        double sum = 0.0;
        int n = 0;
        for (int y = rowStart; y <= rowEnd && y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (opaque[y][x]) {
                    sum += (x + 0.5) / w;
                    n++;
                }
            }
        }
        return n > 0 ? (float) (sum / n) : 0.5f;
    }

    private static boolean hasSplitGap(boolean[][] opaque, int w, int rowStart, int rowEnd) {
        int left = w;
        int right = -1;
        boolean[] any = new boolean[w];
        for (int y = rowStart; y <= rowEnd; y++) {
            for (int x = 0; x < w; x++) {
                if (opaque[y][x]) {
                    any[x] = true;
                    if (x < left) left = x;
                    if (x > right) right = x;
                }
            }
        }
        if (right - left < 3) {
            return false;
        }
        int gapRun = 0;
        for (int x = left + 1; x < right; x++) {
            if (!any[x]) {
                gapRun++;
                if (gapRun >= 2) {
                    return true;
                }
            } else {
                gapRun = 0;
            }
        }
        return false;
    }
}
