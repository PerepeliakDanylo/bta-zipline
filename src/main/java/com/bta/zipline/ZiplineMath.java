package com.bta.zipline;

import net.minecraft.core.util.helper.Side;
import net.minecraft.core.util.phys.AABB;
import net.minecraft.core.world.World;

public final class ZiplineMath {
    public static final int META_FLOOR = 0;
    public static final int META_CEILING = 1;
    public static final int META_WALL_NORTH = 2; // Attached to block at z-1, extends South
    public static final int META_WALL_SOUTH = 3; // Attached to block at z+1, extends North
    public static final int META_WALL_WEST = 4;  // Attached to block at x-1, extends East
    public static final int META_WALL_EAST = 5;  // Attached to block at x+1, extends West

    public static final int TENSION_SLACK = 0;
    public static final int TENSION_NORMAL = 1;
    public static final int TENSION_TAUT = 2;
    public static final int TENSION_HIGH = 3;

    private ZiplineMath() {
    }

    public static int compareBlockPos(int ax, int ay, int az, int bx, int by, int bz) {
        if (ax != bx) return Integer.compare(ax, bx);
        if (ay != by) return Integer.compare(ay, by);
        return Integer.compare(az, bz);
    }

    public static int clampTension(int tension) {
        return Math.max(TENSION_SLACK, Math.min(TENSION_HIGH, tension));
    }

    public static double getSagMultiplier(int tension) {
        switch (clampTension(tension)) {
            case TENSION_SLACK:
                return 1.55;
            case TENSION_TAUT:
                return 0.45;
            case TENSION_HIGH:
                return 0.12;
            case TENSION_NORMAL:
            default:
                return 1.00;
        }
    }

    public static double getSpeedMultiplier(int tension) {
        switch (clampTension(tension)) {
            case TENSION_SLACK:
                return 0.90;
            case TENSION_TAUT:
                return 1.08;
            case TENSION_HIGH:
                return 1.16;
            case TENSION_NORMAL:
            default:
                return 1.00;
        }
    }

    public static int getAnchorMeta(World world, int bx, int by, int bz) {
        if (world != null && world.isBlockLoaded(bx, by, bz)) {
            int meta = world.getBlockMetadata(bx, by, bz);
            if (meta >= 0 && meta <= 5) {
                return meta;
            }
        }
        return META_FLOOR;
    }

    public static double attachX(int bx) {
        return bx + 0.5;
    }

    public static double attachY(int by) {
        return by + 0.82;
    }

    public static double attachZ(int bz) {
        return bz + 0.5;
    }

    public static double attachX(World world, int bx, int by, int bz) {
        int meta = getAnchorMeta(world, bx, by, bz);
        if (meta == META_WALL_WEST) return bx + 0.70;
        if (meta == META_WALL_EAST) return bx + 0.30;
        return bx + 0.5;
    }

    public static double attachY(World world, int bx, int by, int bz) {
        int meta = getAnchorMeta(world, bx, by, bz);
        if (meta == META_FLOOR) return by + 0.82;
        if (meta == META_CEILING) return by + 0.18;
        return by + 0.5;
    }

    public static double attachZ(World world, int bx, int by, int bz) {
        int meta = getAnchorMeta(world, bx, by, bz);
        if (meta == META_WALL_NORTH) return bz + 0.70;
        if (meta == META_WALL_SOUTH) return bz + 0.30;
        return bz + 0.5;
    }

    public static double[] attachPoint(World world, int bx, int by, int bz, int slot) {
        if (!ZiplineConfig.fourSideAnchors || slot < 0 || slot > 3) {
            return new double[]{
                attachX(world, bx, by, bz),
                attachY(world, bx, by, bz),
                attachZ(world, bx, by, bz)
            };
        }

        int meta = getAnchorMeta(world, bx, by, bz);
        switch (meta) {
            case META_CEILING: {
                double y = by + 0.28;
                if (slot == 0) return new double[]{bx + 0.5, y, bz + 0.24};
                if (slot == 1) return new double[]{bx + 0.76, y, bz + 0.5};
                if (slot == 2) return new double[]{bx + 0.5, y, bz + 0.76};
                return new double[]{bx + 0.24, y, bz + 0.5};
            }
            case META_WALL_NORTH:
            case META_WALL_SOUTH: {
                double z = bz + (meta == META_WALL_NORTH ? 0.68 : 0.32);
                if (slot == 0) return new double[]{bx + 0.5, by + 0.76, z};
                if (slot == 1) return new double[]{bx + 0.76, by + 0.5, z};
                if (slot == 2) return new double[]{bx + 0.5, by + 0.24, z};
                return new double[]{bx + 0.24, by + 0.5, z};
            }
            case META_WALL_WEST:
            case META_WALL_EAST: {
                double x = bx + (meta == META_WALL_WEST ? 0.68 : 0.32);
                if (slot == 0) return new double[]{x, by + 0.76, bz + 0.5};
                if (slot == 1) return new double[]{x, by + 0.5, bz + 0.24};
                if (slot == 2) return new double[]{x, by + 0.24, bz + 0.5};
                return new double[]{x, by + 0.5, bz + 0.76};
            }
            case META_FLOOR:
            default: {
                double y = by + 0.72;
                if (slot == 0) return new double[]{bx + 0.5, y, bz + 0.24};
                if (slot == 1) return new double[]{bx + 0.76, y, bz + 0.5};
                if (slot == 2) return new double[]{bx + 0.5, y, bz + 0.76};
                return new double[]{bx + 0.24, y, bz + 0.5};
            }
        }
    }

    public static int sideToSlot(int anchorMeta, Side clickedSide) {
        if (clickedSide == null) {
            return -1;
        }
        switch (anchorMeta) {
            case META_FLOOR:
            case META_CEILING:
                if (clickedSide == Side.NORTH) return 0;
                if (clickedSide == Side.EAST) return 1;
                if (clickedSide == Side.SOUTH) return 2;
                if (clickedSide == Side.WEST) return 3;
                return -1;
            case META_WALL_NORTH:
            case META_WALL_SOUTH:
                if (clickedSide == Side.TOP) return 0;
                if (clickedSide == Side.EAST) return 1;
                if (clickedSide == Side.BOTTOM) return 2;
                if (clickedSide == Side.WEST) return 3;
                return -1;
            case META_WALL_WEST:
            case META_WALL_EAST:
                if (clickedSide == Side.TOP) return 0;
                if (clickedSide == Side.NORTH) return 1;
                if (clickedSide == Side.BOTTOM) return 2;
                if (clickedSide == Side.SOUTH) return 3;
                return -1;
            default:
                return -1;
        }
    }

    public static int bestSlotForDirection(int anchorMeta, double dx, double dy, double dz) {
        switch (anchorMeta) {
            case META_WALL_NORTH:
            case META_WALL_SOUTH: {
                // slots: 0=TOP (+y), 1=EAST (+x), 2=BOTTOM (-y), 3=WEST (-x)
                double[] scores = {dy, dx, -dy, -dx};
                return maxIndex(scores);
            }
            case META_WALL_WEST:
            case META_WALL_EAST: {
                // slots: 0=TOP (+y), 1=NORTH (-z), 2=BOTTOM (-y), 3=SOUTH (+z)
                double[] scores = {dy, -dz, -dy, dz};
                return maxIndex(scores);
            }
            case META_FLOOR:
            case META_CEILING:
            default: {
                // slots: 0=NORTH (-z), 1=EAST (+x), 2=SOUTH (+z), 3=WEST (-x)
                double[] scores = {-dz, dx, dz, -dx};
                return maxIndex(scores);
            }
        }
    }

    private static int maxIndex(double[] vals) {
        int best = 0;
        for (int i = 1; i < vals.length; i++) {
            if (vals[i] > vals[best]) {
                best = i;
            }
        }
        return best;
    }

    public static AABB getAnchorBounds(int meta) {
        switch (meta) {
            case META_CEILING:
                return AABB.getTemporaryBB(0.25, 0.125, 0.25, 0.75, 1.0, 0.75);
            case META_WALL_NORTH:
                return AABB.getTemporaryBB(0.25, 0.25, 0.0, 0.75, 0.75, 0.75);
            case META_WALL_SOUTH:
                return AABB.getTemporaryBB(0.25, 0.25, 0.25, 0.75, 0.75, 1.0);
            case META_WALL_WEST:
                return AABB.getTemporaryBB(0.0, 0.25, 0.25, 0.75, 0.75, 0.75);
            case META_WALL_EAST:
                return AABB.getTemporaryBB(0.25, 0.25, 0.25, 1.0, 0.75, 0.75);
            case META_FLOOR:
            default:
                return AABB.getTemporaryBB(0.25, 0.0, 0.25, 0.75, 0.875, 0.75);
        }
    }

    public static double distance(double ax, double ay, double az, double bx, double by, double bz) {
        double dx = bx - ax;
        double dy = by - ay;
        double dz = bz - az;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public static double getSag(double dist) {
        return getSag(dist, TENSION_NORMAL);
    }

    public static double getSag(double dist, int tension) {
        if (dist <= 3.0 || ZiplineConfig.cableSagFactor <= 0.0001) {
            return 0.0;
        }
        return Math.min(2.8, dist * ZiplineConfig.cableSagFactor * getSagMultiplier(tension));
    }

    public static double[] getPoint(double ax, double ay, double az, double bx, double by, double bz, double t) {
        return getPoint(ax, ay, az, bx, by, bz, TENSION_NORMAL, t);
    }

    public static double[] getPoint(double ax, double ay, double az, double bx, double by, double bz, int tension, double t) {
        double dist = distance(ax, ay, az, bx, by, bz);
        double sag = getSag(dist, tension);
        double x = ax + (bx - ax) * t;
        double z = az + (bz - az) * t;
        double y = ay + (by - ay) * t - 4.0 * sag * t * (1.0 - t);
        return new double[]{x, y, z};
    }

    public static double[] getTangent(double ax, double ay, double az, double bx, double by, double bz, double t) {
        return getTangent(ax, ay, az, bx, by, bz, TENSION_NORMAL, t);
    }

    public static double[] getTangent(double ax, double ay, double az, double bx, double by, double bz, int tension, double t) {
        double dist = distance(ax, ay, az, bx, by, bz);
        double sag = getSag(dist, tension);
        double dx = bx - ax;
        double dz = bz - az;
        double dy = (by - ay) - 4.0 * sag * (1.0 - 2.0 * t);
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-6) {
            return new double[]{1.0, 0.0, 0.0};
        }
        return new double[]{dx / len, dy / len, dz / len};
    }

    public static double[] findClosestT(double ax, double ay, double az, double bx, double by, double bz,
                                        double px, double py, double pz) {
        return findClosestT(ax, ay, az, bx, by, bz, TENSION_NORMAL, px, py, pz);
    }

    /**
     * Finds the closest curve parameter t in [0.02, 0.98] to query point (px, py, pz).
     * Returns {bestT, bestDistSq}.
     */
    public static double[] findClosestT(double ax, double ay, double az, double bx, double by, double bz,
                                        int tension, double px, double py, double pz) {
        double dist = distance(ax, ay, az, bx, by, bz);
        int steps = Math.max(16, (int) Math.ceil(dist * 2.0));
        double bestT = 0.5;
        double bestDistSq = Double.MAX_VALUE;

        for (int i = 0; i <= steps; i++) {
            double t = 0.02 + 0.96 * ((double) i / steps);
            double[] p = getPoint(ax, ay, az, bx, by, bz, tension, t);
            double dx = p[0] - px;
            double dy = p[1] - py;
            double dz = p[2] - pz;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 < bestDistSq) {
                bestDistSq = d2;
                bestT = t;
            }
        }

        double halfStep = 0.96 / steps;
        double lo = Math.max(0.02, bestT - halfStep);
        double hi = Math.min(0.98, bestT + halfStep);
        for (int i = 0; i <= 12; i++) {
            double t = lo + (hi - lo) * (i / 12.0);
            double[] p = getPoint(ax, ay, az, bx, by, bz, tension, t);
            double dx = p[0] - px;
            double dy = p[1] - py;
            double dz = p[2] - pz;
            double d2 = dx * dx + dy * dy + dz * dz;
            if (d2 < bestDistSq) {
                bestDistSq = d2;
                bestT = t;
            }
        }
        return new double[]{bestT, bestDistSq};
    }
}
