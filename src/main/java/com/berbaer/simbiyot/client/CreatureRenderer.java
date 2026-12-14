package com.berbaer.simbiyot.client;

import com.berbaer.simbiyot.CreatureEntity;
import com.berbaer.simbiyot.SimbiyotMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class CreatureRenderer extends EntityRenderer<CreatureEntity> {
    static final ResourceLocation WHITE = new ResourceLocation(SimbiyotMod.ID, "textures/white.png");
    private static final int BODY = 0x123442;
    private static final int TENDRIL = 0x17495A;
    private static final int LIGHT = 0x5CF2E0;

    public CreatureRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(CreatureEntity entity) { return WHITE; }

    @Override
    public void render(CreatureEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Geo geo = new Geo(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), pose);
        double time = entity.tickCount + partial;
        pose.pushPose();
        if (!entity.isBinding()) {
            idle(geo, time, 1.0, light);
        } else {
            Entity owner = entity.level().getEntity(entity.getOwnerId());
            if (owner instanceof LivingEntity living) {
                // Gecikme olmasin diye oyuncunun anlik konumuna tasi
                Vec3 shift = living.getPosition(partial).subtract(entity.getPosition(partial));
                pose.translate(shift.x, shift.y, shift.z);
                binding(geo, pose, time, Mth.rotLerp(partial, living.yBodyRotO, living.yBodyRot), light);
            }
        }
        pose.popPose();
    }

    private void idle(Geo geo, double t, double size, int light) {
        for (int i = 0; i < 8; i++) {
            Vec3[] points = new Vec3[13];
            double[] radius = new double[13];
            for (int n = 0; n < 13; n++) {
                double s = n / 12.0;
                double r = (0.12 + s * 0.85) * size;
                double angle = i * Math.PI / 4 + 0.45 * Math.sin(t * 0.07 + i * 1.7 + s * 3) * s;
                double y = 0.28 * (1 - s) + 0.22 * Math.sin(s * Math.PI) * (1 + 0.6 * Math.sin(t * 0.11 + i * 2.3)) + 0.04;
                points[n] = new Vec3(Math.cos(angle) * r, y * size, Math.sin(angle) * r);
                radius[n] = (0.085 * (1 - s) + 0.012) * size;
            }
            geo.tube(points, radius, TENDRIL, 255, light);
            geo.blob(points[12], 0.03 * size, 0, t, 4, 5, LIGHT, Geo.GLOW);
        }
        double bob = 0.32 + 0.03 * Math.sin(t * 0.1);
        geo.blob(new Vec3(0, bob * size, 0), 0.26 * size, 0.18, t, 10, 14, BODY, light);
        geo.blob(new Vec3(0, (bob + 0.22) * size, 0), 0.09 * size, 0.1, t, 6, 8, LIGHT, Geo.GLOW);
    }

    private void binding(Geo geo, PoseStack pose, double t, float bodyYaw, int light) {
        double shrink = 1 - smooth((t - 10) / 50);
        if (shrink > 0.02) idle(geo, t, shrink, light);

        double grow = smooth((t - 10) / 70);
        double absorb = smooth((t - 120) / 38);
        if (grow > 0.02 && absorb < 0.98) {
            for (int i = 0; i < 6; i++) {
                Vec3[] points = new Vec3[33];
                double[] radius = new double[33];
                for (int n = 0; n < 33; n++) {
                    double s = n / 32.0;
                    double u = s * grow;
                    double angle = i * Math.PI / 3 + u * Math.PI * 2.5 + t * 0.03;
                    double r = (0.40 + 0.95 * Math.exp(-u * 7)) * (1 - 0.45 * absorb);
                    double y = u * 1.9 + 0.05 + 0.03 * Math.sin(t * 0.2 + s * 9 + i);
                    points[n] = new Vec3(Math.cos(angle) * r, y, Math.sin(angle) * r);
                    radius[n] = (0.065 * (1 - s) + 0.014) * (1 - absorb);
                }
                geo.tube(points, radius, TENDRIL, 255, light);
                geo.blob(points[32], 0.045 * (1 - absorb), 0, t, 4, 5, LIGHT, Geo.GLOW);
            }
        }

        double cover = smooth((t - 50) / 65);
        int alpha = (int) (255 * (1 - smooth((t - 125) / 30)));
        if (cover <= 0 || alpha <= 4) return;
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        double top = cover * 1.95;
        part(geo, -0.245, -0.005, 0.00, 0.72, 0.13, top, alpha, light);
        part(geo, 0.005, 0.245, 0.00, 0.72, 0.13, top, alpha, light);
        part(geo, -0.245, 0.245, 0.72, 1.41, 0.13, top, alpha, light);
        part(geo, -0.49, -0.25, 0.71, 1.42, 0.13, top, alpha, light);
        part(geo, 0.25, 0.49, 0.71, 1.42, 0.13, top, alpha, light);
        part(geo, -0.26, 0.26, 1.41, 1.90, 0.26, top, alpha, light);
    }

    private void part(Geo geo, double x0, double x1, double y0, double y1, double depth, double top, int alpha, int light) {
        if (top <= y0) return;
        double high = Math.min(y1, top);
        geo.box(x0, y0, -depth - 0.01, x1, high, depth + 0.01, BODY, alpha, light);
        if (top < y1) {
            geo.box(x0 - 0.02, high - 0.03, -depth - 0.03, x1 + 0.02, high + 0.01, depth + 0.03, LIGHT, alpha, Geo.GLOW);
        }
    }

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }
}
