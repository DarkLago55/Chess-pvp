package com.chesspvp.core;

/**
 * Direction maths for dashes and cones. Uses Minecraft's yaw/pitch convention:
 * yaw 0 looks along +Z (south), yaw 90 along -X (west); pitch positive looks down.
 */
public final class Aim {
    private Aim() {}

    /** Unit vector {x, 0, z} for a yaw in degrees. */
    public static double[] horizontal(double yawDeg) {
        double r = Math.toRadians(yawDeg);
        return new double[]{-Math.sin(r), 0.0, Math.cos(r)};
    }

    /** Unit vector {x, y, z} for the full look direction. */
    public static double[] look(double yawDeg, double pitchDeg) {
        double yr = Math.toRadians(yawDeg);
        double pr = Math.toRadians(pitchDeg);
        double c = Math.cos(pr);
        return new double[]{-Math.sin(yr) * c, -Math.sin(pr), Math.cos(yr) * c};
    }

    /** Snaps to the nearest of north/east/south/west (the rook's lines). */
    public static double[] snapCardinal(double yawDeg) {
        double snapped = Math.round(yawDeg / 90.0) * 90.0;
        return horizontal(snapped);
    }

    /** Snaps to the nearest of the four diagonals (the bishop's lines). */
    public static double[] snapDiagonal(double yawDeg) {
        double snapped = Math.round((yawDeg - 45.0) / 90.0) * 90.0 + 45.0;
        return horizontal(snapped);
    }

    /** True if direction (dx,dy,dz) is within the cone around unit vector look. */
    public static boolean inCone(double[] look, double dx, double dy, double dz, double minDot) {
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-6) return true;
        double dot = (look[0] * dx + look[1] * dy + look[2] * dz) / len;
        return dot >= minDot;
    }

    /** Horizontal unit vector pointing from (fromX,fromZ) to (toX,toZ); {0,0,1} if they coincide. */
    public static double[] awayFrom(double fromX, double fromZ, double toX, double toZ) {
        double dx = toX - fromX;
        double dz = toZ - fromZ;
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0e-6) return new double[]{0.0, 0.0, 1.0};
        return new double[]{dx / len, 0.0, dz / len};
    }
}
