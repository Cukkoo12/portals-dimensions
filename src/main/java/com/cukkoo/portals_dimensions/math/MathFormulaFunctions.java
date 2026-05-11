package com.cukkoo.portals_dimensions.math;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MathFormulaFunctions {

    @FunctionalInterface
    public interface MathFunction {
        double apply(double... args);
    }

    private static final Map<String, MathFunction> FUNCTIONS = new ConcurrentHashMap<>();
    private static final Map<String, Double> CONSTANTS = new ConcurrentHashMap<>();

    static {
        // Trig
        FUNCTIONS.put("sin",  args -> Math.sin(args[0]));
        FUNCTIONS.put("cos",  args -> Math.cos(args[0]));
        FUNCTIONS.put("tan",  args -> Math.tan(args[0]));
        FUNCTIONS.put("asin", args -> Math.asin(args[0]));
        FUNCTIONS.put("acos", args -> Math.acos(args[0]));
        FUNCTIONS.put("atan", args -> Math.atan(args[0]));
        FUNCTIONS.put("atan2", args -> Math.atan2(args[0], args[1]));

        // Hyperbolic
        FUNCTIONS.put("sinh", args -> Math.sinh(args[0]));
        FUNCTIONS.put("cosh", args -> Math.cosh(args[0]));
        FUNCTIONS.put("tanh", args -> Math.tanh(args[0]));

        // Misc math
        FUNCTIONS.put("abs",   args -> Math.abs(args[0]));
        FUNCTIONS.put("sqrt",  args -> Math.sqrt(args[0]));
        FUNCTIONS.put("cbrt",  args -> Math.cbrt(args[0]));
        FUNCTIONS.put("log",   args -> Math.log(args[0]));
        FUNCTIONS.put("log10", args -> Math.log10(args[0]));
        FUNCTIONS.put("exp",   args -> Math.exp(args[0]));
        FUNCTIONS.put("floor", args -> Math.floor(args[0]));
        FUNCTIONS.put("ceil",  args -> Math.ceil(args[0]));
        FUNCTIONS.put("round", args -> (double) Math.round(args[0]));

        // Multi-arg
        FUNCTIONS.put("min",   args -> Math.min(args[0], args[1]));
        FUNCTIONS.put("max",   args -> Math.max(args[0], args[1]));
        FUNCTIONS.put("pow",   args -> Math.pow(args[0], args[1]));
        FUNCTIONS.put("clamp", args -> Math.clamp(args[0], args[1], args[2]));
        FUNCTIONS.put("lerp",  args -> args[0] + (args[1] - args[0]) * args[2]);
        FUNCTIONS.put("sign",  args -> Math.signum(args[0]));

        // Conditional
        FUNCTIONS.put("if", args -> args[0] != 0 ? args[1] : args[2]);

        // Modulo
        FUNCTIONS.put("mod", args -> args[0] % args[1]);

        // Interpolation
        FUNCTIONS.put("smoothstep", args -> {
            double t = Math.clamp((args[2] - args[0]) / (args[1] - args[0]), 0, 1);
            return t * t * (3 - 2 * t);
        });
        FUNCTIONS.put("mix",    args -> args[0] + (args[1] - args[0]) * args[2]);
        FUNCTIONS.put("step",   args -> args[1] >= args[0] ? 1.0 : 0.0);

        // Distance
        FUNCTIONS.put("distance", args -> Math.sqrt(
            (args[0] - args[2]) * (args[0] - args[2]) + (args[1] - args[3]) * (args[1] - args[3])));

        // 2D noise — simple hash-based, domain [-1, 1]
        FUNCTIONS.put("noise", args -> {
            double x = args[0], z = args[1];
            int ix = (int) Math.floor(x), iz = (int) Math.floor(z);
            double fx = x - ix, fz = z - iz;
            fx = fx * fx * (3 - 2 * fx); // smoothstep
            fz = fz * fz * (3 - 2 * fz);
            double n00 = hash2d(ix, iz);
            double n10 = hash2d(ix + 1, iz);
            double n01 = hash2d(ix, iz + 1);
            double n11 = hash2d(ix + 1, iz + 1);
            double nx0 = n00 + (n10 - n00) * fx;
            double nx1 = n01 + (n11 - n01) * fx;
            return nx0 + (nx1 - nx0) * fz;
        });

        // 3D value noise
        FUNCTIONS.put("noise3d", args -> {
            double x = args[0], y = args[1], z = args[2];
            int ix = (int) Math.floor(x), iy = (int) Math.floor(y), iz = (int) Math.floor(z);
            double fx = x - ix, fy = y - iy, fz = z - iz;
            fx = fx * fx * (3 - 2 * fx);
            fy = fy * fy * (3 - 2 * fy);
            fz = fz * fz * (3 - 2 * fz);
            double n000 = hash3d(ix, iy, iz), n100 = hash3d(ix+1, iy, iz);
            double n010 = hash3d(ix, iy+1, iz), n110 = hash3d(ix+1, iy+1, iz);
            double n001 = hash3d(ix, iy, iz+1), n101 = hash3d(ix+1, iy, iz+1);
            double n011 = hash3d(ix, iy+1, iz+1), n111 = hash3d(ix+1, iy+1, iz+1);
            double nx00 = n000 + (n100 - n000) * fx, nx10 = n010 + (n110 - n010) * fx;
            double nx01 = n001 + (n101 - n001) * fx, nx11 = n011 + (n111 - n011) * fx;
            double nxy0 = nx00 + (nx10 - nx00) * fy, nxy1 = nx01 + (nx11 - nx01) * fy;
            return nxy0 + (nxy1 - nxy0) * fz;
        });

        // Ridged multifractal noise (2D)
        FUNCTIONS.put("ridged", args -> {
            double x = args[0] * 0.03, z = args[1] * 0.03;
            double val = 0, weight = 1.0, amp = 1.0, freq = 1.0, gain = 0.5;
            for (int o = 0; o < 4; o++) {
                double n = Math.abs(hash2d(
                    (int)Math.floor(x*freq), (int)Math.floor(z*freq)));
                n = 1.0 - n;
                val += n * amp * weight;
                weight = Math.min(weight * n * 2, 1.0);
                amp *= gain; freq *= 2;
            }
            return val * 2 - 1;
        });

        // Voronoi/Worley noise (2D)
        FUNCTIONS.put("voronoi", args -> {
            double x = args[0], z = args[1];
            int cx = (int) Math.floor(x), cz = (int) Math.floor(z);
            double minDist = Double.MAX_VALUE;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    double rx = hash2d(cx + dx, cz + dz) * 0.5 + 0.5;
                    double rz = hash2d(cx + dx * 31, cz + dz * 73) * 0.5 + 0.5;
                    double px = cx + dx + rx, pz = cz + dz + rz;
                    double d = (x - px) * (x - px) + (z - pz) * (z - pz);
                    if (d < minDist) minDist = d;
                }
            }
            return Math.sqrt(minDist) * 1.4 - 0.5;
        });

        // Constants
        CONSTANTS.put("pi", Math.PI);
        CONSTANTS.put("e",  Math.E);
    }

    private static double hash2d(int x, int z) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >> 13)) * 1274126177;
        h = h ^ (h >> 16);
        return (h & 0x7FFFFFFF) / (double) 0x7FFFFFFF * 2.0 - 1.0;
    }

    private static double hash3d(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1440462173;
        h = (h ^ (h >> 13)) * 1274126177;
        h = h ^ (h >> 16);
        return (h & 0x7FFFFFFF) / (double) 0x7FFFFFFF * 2.0 - 1.0;
    }

    public static MathFunction get(String name) {
        return FUNCTIONS.get(name.toLowerCase());
    }

    public static boolean isFunction(String name) {
        return FUNCTIONS.containsKey(name.toLowerCase());
    }

    public static boolean isConstant(String name) {
        return CONSTANTS.containsKey(name.toLowerCase());
    }

    public static Double getConstant(String name) {
        return CONSTANTS.get(name.toLowerCase());
    }
}
