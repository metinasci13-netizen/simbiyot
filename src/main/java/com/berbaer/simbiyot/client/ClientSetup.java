package com.berbaer.simbiyot.client;

import com.berbaer.simbiyot.SimbiyotMod;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SimbiyotMod.ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(SimbiyotMod.METEOR.get(), MeteorRenderer::new);
        event.registerEntityRenderer(SimbiyotMod.CREATURE.get(), CreatureRenderer::new);
        event.registerEntityRenderer(SimbiyotMod.STRIKE.get(), StrikeRenderer::new);
    }
}
