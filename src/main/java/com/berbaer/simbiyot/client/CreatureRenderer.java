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
    private static final int BODY = 0x09090C;
    private static final int TENDRIL = 0x17171E;

    public CreatureRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(CreatureEntity entity) { return WHITE; }

    @Override
    public void render(CreatureEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Geo geo = new Geo(buffers.getBuffer(RenderType.entityTranslucent(WHITE)), pose);
        double time = entity.tickCount + partial;
        pose.pushPose();
        if (!entity.isBinding()) {
            body(geo, time, 0.75 + 0.08 * Math.sin(time * 0.07), 1.0, light);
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

    // Havada suzulen govde: yukarida kisa, asagida uzun toplam 26 dokunac
    private void body(Geo geo, double t, double height, double size, int light) {
        for (int i = 0; i < 26; i++) {
            boolean upper = i < 12;
            double base = i * 2.39996;
            double length = upper ? 0.45 + 0.20 * (i % 3) / 2.0 : 0.70 + 0.35 * (i % 4) / 3.0;
            Vec3[] points = new Vec3[13];
            double[] radius = new double[13];
            for (int n = 0; n < 13; n++) {
                double s = n / 12.0;
                double angle = base + 0.6 * Math.sin(t * 0.08 + i + s * 4) * s;
                double r = (0.08 + s * length * (upper ? 0.75 : 0.55) + 0.08 * Math.sin(t * 0.13 + i * 1.3 + s * 6) * s) * size;
                double y = upper
                        ? s * length * 0.9 + 0.10 * Math.sin(t * 0.10 + i + s * 5) * s
                        : -s * length * 0.8 + 0.22 * s * s * (1 + Math.sin(t * 0.09 + i * 0.7));
                points[n] = new Vec3(Math.cos(angle) * r, height + y * size, Math.sin(angle) * r);
                radius[n] = (0.055 * (1 - s) + 0.006) * size;
            }
            geo.tube(points, radius, i % 2 == 0 ? BODY : TENDRIL, 255, light);
        }
        geo.blob(new Vec3(0, height, 0), 0.24 * size, 0.35, t, 10, 14, BODY, light);
    }

    private void binding(Geo geo, PoseStack pose, double t, float bodyYaw, int light) {
        double rise = smooth(t / 40);
        double absorb = smooth((t - 118) / 40);
        double height = 0.75 + 1.65 * rise - 0.75 * absorb;
        double size = 1 - 0.95 * absorb;
        if (absorb < 0.98) body(geo, t, height, size, light);

        // Dokunaclar tepeden asagi, ters yonlerde orulerek iner
        double grow = smooth((t - 25) / 65);
        if (grow > 0.02 && absorb < 0.98) {
            for (int i = 0; i < 18; i++) {
                Vec3[] points = new Vec3[29];
                double[] radius = new double[29];
                int turn = i % 2 == 0 ? 1 : -1;
                for (int n = 0; n < 29; n++) {
                    double s = n / 28.0;
                    double u = s * grow;
                    double angle = i * Math.PI / 9 + turn * u * Math.PI * (1.1 + 0.3 * (i % 3)) + 0.12 * Math.sin(t * 0.12 + i + s * 7);
                    double r = (0.06 + 0.46 * smooth(u * 5) + 0.05 * Math.sin(t * 0.17 + i + s * 8)) * (1 - 0.4 * absorb);
                    double y = height - u * (height - 0.03);
                    points[n] = new Vec3(Math.cos(angle) * r, y, Math.sin(angle) * r);
                    radius[n] = (0.038 * (1 - s) + 0.008) * (1 - absorb);
                }
                geo.tube(points, radius, i % 2 == 0 ? BODY : TENDRIL, 255, light);
            }
        }

        double cover = smooth((t - 50) / 65);
        int alpha = (int) (255 * (1 - smooth((t - 125) / 30)));
        if (cover <= 0 || alpha <= 4) return;
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        double bottom = 1.95 * (1 - cover);
        part(geo, -0.245, -0.005, 0.00, 0.72, 0.13, bottom, alpha, light);
        part(geo, 0.005, 0.245, 0.00, 0.72, 0.13, bottom, alpha, light);
        part(geo, -0.245, 0.245, 0.72, 1.41, 0.13, bottom, alpha, light);
        part(geo, -0.49, -0.25, 0.71, 1.42, 0.13, bottom, alpha, light);
        part(geo, 0.25, 0.49, 0.71, 1.42, 0.13, bottom, alpha, light);
        part(geo, -0.26, 0.26, 1.41, 1.90, 0.26, bottom, alpha, light);
    }

    private void part(Geo geo, double x0, double x1, double y0, double y1, double depth, double bottom, int alpha, int light) {
        if (bottom >= y1) return;
        geo.box(x0, Math.max(y0, bottom), -depth - 0.01, x1, y1, depth + 0.01, BODY, alpha, light);
    }

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }
}
