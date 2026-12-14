package com.berbaer.simbiyot.client;

import com.berbaer.simbiyot.Network;
import com.berbaer.simbiyot.SimbiyotMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = SimbiyotMod.ID, value = Dist.CLIENT)
public final class AttackInput {
    @SubscribeEvent
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isAttack() || game.player == null || !game.player.getMainHandItem().isEmpty()) return;
        // Blok kirarken dokunac cikmasin
        if (game.hitResult != null && game.hitResult.getType() == HitResult.Type.BLOCK) return;
        Network.CHANNEL.sendToServer(new Network.Attack());
    }
}
