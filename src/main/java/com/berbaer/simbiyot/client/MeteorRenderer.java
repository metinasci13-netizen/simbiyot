package com.berbaer.simbiyot.client;

import com.berbaer.simbiyot.MeteorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

public class MeteorRenderer extends EntityRenderer<MeteorEntity> {
    public MeteorRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public ResourceLocation getTextureLocation(MeteorEntity entity) { return CreatureRenderer.WHITE; }

    @Override
    public void render(MeteorEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Geo geo = new Geo(buffers.getBuffer(RenderType.entityTranslucent(CreatureRenderer.WHITE)), pose);
        pose.pushPose();
        double left = 0;
        if (!entity.isLanded()) {
            left = Math.max(0, 1 - (entity.tickCount + partial) / (double) MeteorEntity.FALL_TICKS);
        }
        pose.translate(20 * left, 40 * left + 0.7, 20 * left);
        if (!entity.isLanded()) {
            pose.mulPose(Axis.XP.rotationDegrees((entity.tickCount + partial) * 12));
        }
        // Dis kaya (sabit puruzlu) ve disari firlayan isikli kristaller
        geo.blob(Vec3.ZERO, 0.95, 0.28, 11, 7, 9, 0x282A36, light);
        for (int i = 0; i < 9; i++) {
            double y = 1 - 2 * (i + 0.5) / 9;
            double ring = Math.sqrt(1 - y * y);
            double angle = i * 2.4;
            Vec3 direction = new Vec3(Math.cos(angle) * ring, y, Math.sin(angle) * ring);
            double length = 1.25 + 0.25 * (i % 3);
            geo.tube(new Vec3[]{direction.scale(0.6), direction.scale(length * 0.85), direction.scale(length)},
                    new double[]{0.17, 0.12, 0.0}, 0x5CF2E0, 255, Geo.GLOW);
        }
        pose.popPose();
    }
}
