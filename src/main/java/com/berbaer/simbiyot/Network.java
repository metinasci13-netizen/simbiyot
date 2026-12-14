package com.berbaer.simbiyot;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** Istemcideki saldiri tusunu sunucuya bildirir. */
public final class Network {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SimbiyotMod.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static class Attack { }

    static void register() {
        CHANNEL.registerMessage(0, Attack.class, (message, buffer) -> { }, buffer -> new Attack(), (message, context) -> {
            context.get().enqueueWork(() -> {
                ServerPlayer player = context.get().getSender();
                if (player != null) SimbiyotMod.attack(player);
            });
            context.get().setPacketHandled(true);
        });
    }
}
