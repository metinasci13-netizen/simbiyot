package com.berbaer.simbiyot.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;

/** Kodla cizilen sekiller: boru (dokunac), puruzlu kure, kutu. */
final class Geo {
    static final int GLOW = 0xF000F0;

    private final VertexConsumer buffer;
    private final PoseStack pose;

    Geo(VertexConsumer buffer, PoseStack pose) {
        this.buffer = buffer;
        this.pose = pose;
    }

    void quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int rgb, int alpha, int light) {
        Vec3 n = b.subtract(a).cross(c.subtract(a));
        if (n.lengthSqr() < 1.0E-10) n = c.subtract(a).cross(d.subtract(a));
        n = n.lengthSqr() < 1.0E-10 ? new Vec3(0, 1, 0) : n.normalize();
        for (Vec3 v : new Vec3[]{a, b, c, d}) {
            buffer.vertex(pose.last().pose(), (float) v.x, (float) v.y, (float) v.z)
                    .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, alpha)
                    .uv(0.5F, 0.5F)
                    .overlayCoords(OverlayTexture.NO_OVERLAY)
                    .uv2(light)
                    .normal(pose.last().normal(), (float) n.x, (float) n.y, (float) n.z)
                    .endVertex();
        }
    }

    void tube(Vec3[] points, double[] radius, int rgb, int alpha, int light) {
        int sides = 6;
        Vec3[] previous = null;
        for (int i = 0; i < points.length; i++) {
            Vec3 tangent = points[Math.min(i + 1, points.length - 1)].subtract(points[Math.max(i - 1, 0)]).normalize();
            Vec3 up = Math.abs(tangent.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
            Vec3 side = tangent.cross(up).normalize();
            Vec3 other = side.cross(tangent).normalize();
            Vec3[] ring = new Vec3[sides];
            for (int k = 0; k < sides; k++) {
                double a = Math.PI * 2 * k / sides;
                ring[k] = points[i].add(side.scale(Math.cos(a) * radius[i])).add(other.scale(Math.sin(a) * radius[i]));
            }
            if (previous != null) {
                for (int k = 0; k < sides; k++) {
                    int next = (k + 1) % sides;
                    quad(previous[k], previous[next], ring[next], ring[k], rgb, alpha, light);
                }
            }
            previous = ring;
        }
    }

    void blob(Vec3 center, double r, double wobble, double time, int lat, int lon, int rgb, int light) {
        for (int i = 0; i < lat; i++) {
            for (int j = 0; j < lon; j++) {
                quad(point(center, r, wobble, time, i, j, lat, lon), point(center, r, wobble, time, i + 1, j, lat, lon),
                        point(center, r, wobble, time, i + 1, j + 1, lat, lon), point(center, r, wobble, time, i, j + 1, lat, lon),
                        rgb, 255, light);
            }
        }
    }

    private Vec3 point(Vec3 c, double r, double wobble, double time, int i, int j, int lat, int lon) {
        double theta = Math.PI * i / lat;
        double phi = Math.PI * 2 * (j % lon) / lon;
        double s = Math.sin(theta);
        double k = r * (1 + wobble * Math.sin(3 * theta + time * 0.15) * s * Math.sin(2 * phi + time * 0.1));
        return c.add(k * s * Math.cos(phi), k * Math.cos(theta), k * s * Math.sin(phi));
    }

    void box(double x0, double y0, double z0, double x1, double y1, double z1, int rgb, int alpha, int light) {
        Vec3 a = new Vec3(x0, y0, z0), b = new Vec3(x1, y0, z0), c = new Vec3(x1, y0, z1), d = new Vec3(x0, y0, z1);
        Vec3 e = new Vec3(x0, y1, z0), f = new Vec3(x1, y1, z0), g = new Vec3(x1, y1, z1), h = new Vec3(x0, y1, z1);
        quad(a, b, c, d, rgb, alpha, light);
        quad(e, h, g, f, rgb, alpha, light);
        quad(a, e, f, b, rgb, alpha, light);
        quad(c, g, h, d, rgb, alpha, light);
        quad(b, f, g, c, rgb, alpha, light);
        quad(d, h, e, a, rgb, alpha, light);
    }
}
