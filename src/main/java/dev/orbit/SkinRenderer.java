package dev.orbit;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;

public final class SkinRenderer {

    private SkinRenderer() {}

    public static final class Texture {
        final int[] px = new int[64 * 64];
        final boolean slim;

        Texture(boolean slim) {
            this.slim = slim;
        }
    }

    public static Texture load(Path path, boolean slim) {
        try {
            BufferedImage img = ImageIO.read(path.toFile());
            if (img == null) return null;
            int w = img.getWidth();
            int h = img.getHeight();
            if (w < 64 || w % 64 != 0 || (h != w && h != w / 2)) return null;

            int f = w / 64;
            boolean legacy = h == w / 2;
            Texture t = new Texture(slim);
            int rows = legacy ? 32 : 64;
            for (int y = 0; y < rows; y++) {
                for (int x = 0; x < 64; x++) {
                    t.px[y * 64 + x] = img.getRGB(x * f + f / 2, y * f + f / 2);
                }
            }
            if (legacy) convertLegacy(t.px);
            return t;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static void convertLegacy(int[] p) {
        copyRect(p, 4, 16, 20, 48, 4, 4);
        copyRect(p, 8, 16, 24, 48, 4, 4);
        copyRect(p, 0, 20, 24, 52, 4, 12);
        copyRect(p, 4, 20, 20, 52, 4, 12);
        copyRect(p, 8, 20, 16, 52, 4, 12);
        copyRect(p, 12, 20, 28, 52, 4, 12);
        copyRect(p, 44, 16, 36, 48, 4, 4);
        copyRect(p, 48, 16, 40, 48, 4, 4);
        copyRect(p, 40, 20, 40, 52, 4, 12);
        copyRect(p, 44, 20, 36, 52, 4, 12);
        copyRect(p, 48, 20, 32, 52, 4, 12);
        copyRect(p, 52, 20, 44, 52, 4, 12);
    }

    private static void copyRect(int[] p, int sx, int sy, int dx, int dy, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                p[(dy + y) * 64 + dx + (w - 1 - x)] = p[(sy + y) * 64 + sx + x];
            }
        }
    }

    private record Box(double x0, double y0, double z0, double x1, double y1, double z1,
                       int u, int v, int w, int h, int d) {}

    private static final Box[] CLASSIC = buildModel(false);
    private static final Box[] SLIM = buildModel(true);

    private static Box[] buildModel(boolean slim) {
        int aw = slim ? 3 : 4;
        List<Box> b = new ArrayList<>();
        b.add(box(-4, 24, -4, 8, 8, 8, 0, 0, 0));
        b.add(box(-4, 12, -2, 8, 12, 4, 16, 16, 0));
        b.add(box(-4 - aw, 12, -2, aw, 12, 4, 40, 16, 0));
        b.add(box(4, 12, -2, aw, 12, 4, 32, 48, 0));
        b.add(box(-4, 0, -2, 4, 12, 4, 0, 16, 0));
        b.add(box(0, 0, -2, 4, 12, 4, 16, 48, 0));
        b.add(box(-4, 24, -4, 8, 8, 8, 32, 0, 0.5));
        b.add(box(-4, 12, -2, 8, 12, 4, 16, 32, 0.25));
        b.add(box(-4 - aw, 12, -2, aw, 12, 4, 40, 32, 0.25));
        b.add(box(4, 12, -2, aw, 12, 4, 48, 48, 0.25));
        b.add(box(-4, 0, -2, 4, 12, 4, 0, 32, 0.25));
        b.add(box(0, 0, -2, 4, 12, 4, 0, 48, 0.25));
        return b.toArray(new Box[0]);
    }

    private static Box box(double x, double y, double z, int w, int h, int d, int u, int v, double e) {
        return new Box(x - e, y - e, z - e, x + w + e, y + h + e, z + d + e, u, v, w, h, d);
    }

    public static int[] render(Texture tex, int w, int h, double scale, double yawDeg, double pitchDeg) {
        int[] out = new int[w * h];
        Box[] model = tex.slim ? SLIM : CLASSIC;

        double yaw = Math.toRadians(yawDeg);
        double pitch = Math.toRadians(pitchDeg);
        double cy = Math.cos(yaw), sy = Math.sin(yaw);
        double cp = Math.cos(pitch), sp = Math.sin(pitch);

        double[] dir = inverse(0, 0, -1, cy, sy, cp, sp);
        double[] far = inverse(0, 0, 60, cy, sy, cp, sp);

        double lx = -0.35, ly = 0.75, lz = 0.55;
        double ll = Math.sqrt(lx * lx + ly * ly + lz * lz);
        lx /= ll;
        ly /= ll;
        lz /= ll;

        for (int py = 0; py < h; py++) {
            double vy = (h / 2.0 - (py + 0.5)) / scale;
            for (int pxl = 0; pxl < w; pxl++) {
                double vx = (pxl + 0.5 - w / 2.0) / scale;
                double[] o = inverse(vx, vy, 0, cy, sy, cp, sp);
                double ox = o[0] + far[0];
                double oy = o[1] + far[1] + 16;
                double oz = o[2] + far[2];

                double bestT = Double.MAX_VALUE;
                int bestColor = 0;

                for (Box bx : model) {
                    double tmin = -Double.MAX_VALUE, tmax = Double.MAX_VALUE;
                    int axis = -1;
                    boolean neg = false;
                    boolean miss = false;
                    for (int a = 0; a < 3; a++) {
                        double oa = a == 0 ? ox : a == 1 ? oy : oz;
                        double da = a == 0 ? dir[0] : a == 1 ? dir[1] : dir[2];
                        double lo = a == 0 ? bx.x0 : a == 1 ? bx.y0 : bx.z0;
                        double hi = a == 0 ? bx.x1 : a == 1 ? bx.y1 : bx.z1;
                        if (Math.abs(da) < 1e-9) {
                            if (oa < lo || oa > hi) {
                                miss = true;
                                break;
                            }
                            continue;
                        }
                        double t1 = (lo - oa) / da;
                        double t2 = (hi - oa) / da;
                        boolean enterLow = t1 < t2;
                        double tn = Math.min(t1, t2);
                        double tf = Math.max(t1, t2);
                        if (tn > tmin) {
                            tmin = tn;
                            axis = a;
                            neg = enterLow;
                        }
                        if (tf < tmax) tmax = tf;
                        if (tmin > tmax) {
                            miss = true;
                            break;
                        }
                    }
                    if (miss || axis < 0 || tmin >= bestT) continue;

                    double hx = ox + dir[0] * tmin;
                    double hy = oy + dir[1] * tmin;
                    double hz = oz + dir[2] * tmin;
                    double fx = (hx - bx.x0) / (bx.x1 - bx.x0);
                    double fy = (hy - bx.y0) / (bx.y1 - bx.y0);
                    double fz = (hz - bx.z0) / (bx.z1 - bx.z0);

                    double tu, tv;
                    double nx = 0, ny = 0, nz = 0;
                    if (axis == 2) {
                        if (neg) {
                            nz = -1;
                            tu = bx.u + 2 * bx.d + bx.w + (1 - fx) * bx.w;
                        } else {
                            nz = 1;
                            tu = bx.u + bx.d + fx * bx.w;
                        }
                        tv = bx.v + bx.d + (1 - fy) * bx.h;
                    } else if (axis == 0) {
                        if (neg) {
                            nx = -1;
                            tu = bx.u + fz * bx.d;
                        } else {
                            nx = 1;
                            tu = bx.u + bx.d + bx.w + (1 - fz) * bx.d;
                        }
                        tv = bx.v + bx.d + (1 - fy) * bx.h;
                    } else {
                        if (neg) {
                            ny = -1;
                            tu = bx.u + bx.d + bx.w + fx * bx.w;
                            tv = bx.v + (1 - fz) * bx.d;
                        } else {
                            ny = 1;
                            tu = bx.u + bx.d + fx * bx.w;
                            tv = bx.v + fz * bx.d;
                        }
                    }

                    int ix = Math.max(0, Math.min(63, (int) Math.floor(tu)));
                    int iy = Math.max(0, Math.min(63, (int) Math.floor(tv)));
                    int argb = tex.px[iy * 64 + ix];
                    if ((argb >>> 24) < 128) continue;

                    double wx = nx * cy + nz * sy;
                    double wy0 = ny;
                    double wz = -nx * sy + nz * cy;
                    double vyN = wy0 * cp - wz * sp;
                    double vzN = wy0 * sp + wz * cp;
                    double vxN = wx;
                    double dot = Math.max(0, vxN * lx + vyN * ly + vzN * lz);
                    double shade = 0.55 + 0.45 * dot;

                    int r = (int) (((argb >> 16) & 0xFF) * shade);
                    int g = (int) (((argb >> 8) & 0xFF) * shade);
                    int b = (int) ((argb & 0xFF) * shade);
                    bestT = tmin;
                    bestColor = 0xFF000000 | (r << 16) | (g << 8) | b;
                }
                out[py * w + pxl] = bestColor;
            }
        }
        return out;
    }

    private static double[] inverse(double x, double y, double z, double cy, double sy, double cp, double sp) {
        double y1 = y * cp + z * sp;
        double z1 = -y * sp + z * cp;
        double x2 = x * cy - z1 * sy;
        double z2 = x * sy + z1 * cy;
        return new double[] {x2, y1, z2};
    }

    public static int[] runs(int[] img, int w, int h) {
        int[] tmp = new int[Math.max(16, w * h / 2 * 4)];
        int n = 0;
        for (int y = 0; y < h; y++) {
            int x = 0;
            while (x < w) {
                int c = img[y * w + x];
                if (c == 0) {
                    x++;
                    continue;
                }
                int s = x;
                while (x < w && img[y * w + x] == c) x++;
                if (n + 4 > tmp.length) tmp = java.util.Arrays.copyOf(tmp, tmp.length * 2);
                tmp[n++] = s;
                tmp[n++] = x;
                tmp[n++] = y;
                tmp[n++] = c;
            }
        }
        return java.util.Arrays.copyOf(tmp, n);
    }
          }
