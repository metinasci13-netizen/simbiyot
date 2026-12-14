package com.berbaer.simbiyot.client;

import com.berbaer.simbiyot.StrikeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StrikeRenderer extends EntityRenderer<StrikeEntity> {
    private static final int DARK = 0x09090C;
    private static final int SHINE = 0x25252F;

    public StrikeRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(StrikeEntity entity) { return CreatureRenderer.WHITE; }

    @Override
    public void render(StrikeEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (!(entity.level().getEntity(entity.getOwnerId()) instanceof LivingEntity owner)) return;
        Geo geo = new Geo(buffers.getBuffer(RenderType.entityTranslucent(CreatureRenderer.WHITE)), pose);
        pose.pushPose();
        Vec3 shift = owner.getPosition(partial).subtract(entity.getPosition(partial));
        pose.translate(shift.x, shift.y, shift.z);

        Vec3 look = owner.getViewVector(partial);
        double turn = Math.toRadians(owner.getViewYRot(partial));
        Vec3 right = new Vec3(-Math.cos(turn), 0, -Math.sin(turn));
        Vec3 flat = new Vec3(-Math.sin(turn), 0, Math.cos(turn));
        Vec3 eye = new Vec3(0, owner.getEyeHeight(), 0);

        double t = entity.tickCount + partial;
        int move = entity.getMove();
        int end = StrikeEntity.duration(move);
        double out = t < 4 ? smooth(t / 4) : t < 6 ? 1 : 1 - smooth((t - 6) / (end - 6));

        if (move == 0) {
            Vec3 start = right.scale(0.38).add(0, 1.25, 0);
            Vec3 tip = start.lerp(eye.add(look.scale(5.0)).add(0, -0.2, 0), out);
            Vec3 bend = start.lerp(tip, 0.5).add(right.scale(0.8 * (1 - smooth(t / 5)))).add(0, 0.25, 0);
            arm(geo, start, bend, tip, 0.17, 0.14, t, light);
        } else if (move == 1) {
            double swing = smooth((t - 1) / 7);
            for (int side = -1; side <= 1; side += 2) {
                Vec3 start = right.scale(0.38 * side).add(0, 1.25, 0);
                double angle = side * (1.5 - 2.2 * swing);
                Vec3 aim = flat.scale(Math.cos(angle)).add(right.scale(Math.sin(angle)));
                Vec3 tip = start.lerp(start.add(aim.scale(4.2)).add(0, -0.25 + 0.25 * side, 0), out);
                Vec3 bend = start.lerp(tip, 0.55).add(right.scale(0.9 * side * out));
                arm(geo, start, bend, tip, 0.14, 0.12, t + side, light);
            }
        } else {
            Vec3 start = flat.scale(-0.2).add(0, 1.35, 0);
            double angle = 1.9 - 2.3 * smooth((t - 1) / 5);
            Vec3 aim = flat.scale(Math.cos(angle)).add(0, Math.sin(angle), 0);
            Vec3 tip = start.lerp(start.add(aim.scale(3.8)), out);
            Vec3 bend = start.lerp(tip, 0.5).add(0, 1.2 * out, 0);
            arm(geo, start, bend, tip, 0.30, 0.45, t, light);
        }

        // Sirttan fiskiran kisa dokunaclar
        for (int i = 0; i < 10; i++) {
            double a = i * Math.PI / 5;
            Vec3 start = flat.scale(-0.15).add(0, 1.15, 0);
            Vec3 aim = right.scale(Math.cos(a)).add(0, Math.sin(a), 0).subtract(flat.scale(0.6)).normalize();
            Vec3 tip = start.add(aim.scale((0.5 + 0.25 * (i % 3)) * out));
            Vec3 bend = start.lerp(tip, 0.5).add(0, 0.18 * Math.sin(t * 0.9 + i), 0);
            strand(geo, start, bend, tip, 0.05, 0.008, 0, t, DARK, light);
        }
        pose.popPose();
    }

    // Kalin ana govde, etrafinda dolanan iki ince damar ve ucta yumru
    private void arm(Geo geo, Vec3 start, Vec3 bend, Vec3 tip, double thick, double fist, double t, int light) {
        if (start.distanceTo(tip) < 0.1) return;
        strand(geo, start, bend, tip, thick, thick * 0.45, 0, t, DARK, light);
        strand(geo, start, bend, tip, thick * 0.35, 0.015, thick * 1.05, t, SHINE, light);
        strand(geo, start, bend, tip, thick * 0.28, 0.012, -thick * 1.05, t, SHINE, light);
        geo.blob(tip, fist, 0.3, t * 3, 7, 9, DARK, light);
    }

    private void strand(Geo geo, Vec3 start, Vec3 bend, Vec3 tip, double from, double to, double twist,
                        double t, int color, int light) {
        Vec3[] points = new Vec3[17];
        double[] radius = new double[17];
        Vec3 line = tip.subtract(start).normalize();
        Vec3 side = line.cross(Math.abs(line.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize();
        Vec3 other = side.cross(line);
        for (int n = 0; n < 17; n++) {
            double s = n / 16.0;
            Vec3 p = start.scale((1 - s) * (1 - s)).add(bend.scale(2 * s * (1 - s))).add(tip.scale(s * s));
            double a = s * 11 + t * 0.6;
            double offset = twist * (1 - 0.6 * s);
            points[n] = p.add(side.scale(Math.cos(a) * offset)).add(other.scale(Math.sin(a) * offset));
            radius[n] = from + (to - from) * s;
        }
        geo.tube(points, radius, color, 255, light);
    }

    private static double smooth(double x) {
        x = Math.max(0, Math.min(1, x));
        return x * x * (3 - 2 * x);
    }
}
