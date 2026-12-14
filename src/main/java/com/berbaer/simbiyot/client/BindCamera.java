package com.berbaer.simbiyot.client;

import com.berbaer.simbiyot.CreatureEntity;
import com.berbaer.simbiyot.SimbiyotMod;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Baglanma sirasinda animasyon gorulsun diye kamerayi one alir, bitince eski haline getirir. */
@Mod.EventBusSubscriber(modid = SimbiyotMod.ID, value = Dist.CLIENT)
public final class BindCamera {
    private static CameraType before;

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null) {
            restore(game);
            return;
        }
        boolean binding = false;
        for (Entity entity : game.level.entitiesForRendering()) {
            if (entity instanceof CreatureEntity creature && creature.getOwnerId() == game.player.getId()) {
                binding = true;
                break;
            }
        }
        if (binding && before == null) {
            before = game.options.getCameraType();
            game.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        } else if (!binding) {
            restore(game);
        }
    }

    private static void restore(Minecraft game) {
        if (before != null) {
            game.options.setCameraType(before);
            before = null;
        }
    }
}
