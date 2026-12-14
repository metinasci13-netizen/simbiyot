package com.berbaer.simbiyot;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Mod(SimbiyotMod.ID)
@Mod.EventBusSubscriber(modid = SimbiyotMod.ID)
public class SimbiyotMod {
    public static final String ID = "simbiyot";

    private static final int FALL_TICKS = 60;
    private static final Map<UUID, Meteor> METEORS = new HashMap<>();

    private static class Meteor {
        final ServerLevel level;
        final BlockPos target;
        int age = 0;

        Meteor(ServerLevel level, BlockPos target) {
            this.level = level;
            this.target = target;
        }
    }

    // Oyuncu olunce silinmeyen kayit alani
    private static CompoundTag data(Player player) {
        CompoundTag root = player.getPersistentData();
        if (!root.contains(Player.PERSISTED_NBT_TAG)) {
            root.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        }
        return root.getCompound(Player.PERSISTED_NBT_TAG);
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("simbiyot")
                .then(Commands.literal("meteor")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            startMeteor(context.getSource().getPlayerOrException());
                            return 1;
                        })));
    }

    private static void startMeteor(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        Vec3 look = player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        int x = (int) Math.floor(player.getX() + flat.x * 15);
        int z = (int) Math.floor(player.getZ() + flat.z * 15);
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);

        METEORS.put(player.getUUID(), new Meteor(level, new BlockPos(x, y, z)));
        player.sendSystemMessage(Component.literal("Gokyuzunde bir sey parliyor...")
                .withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        tickMeteor(player);
        tickSymbiote(player);
    }

    private static void tickMeteor(ServerPlayer player) {
        Meteor meteor = METEORS.get(player.getUUID());
        if (meteor == null) return;

        meteor.age++;
        double left = 1.0 - (double) meteor.age / FALL_TICKS;
        double x = meteor.target.getX() + 0.5 + 20 * left;
        double y = meteor.target.getY() + 40 * left;
        double z = meteor.target.getZ() + 0.5 + 20 * left;

        meteor.level.sendParticles(player, ParticleTypes.FLAME, true, x, y, z, 30, 0.5, 0.5, 0.5, 0.02);
        meteor.level.sendParticles(player, ParticleTypes.LARGE_SMOKE, true, x, y, z, 15, 0.7, 0.7, 0.7, 0.01);
        meteor.level.sendParticles(player, ParticleTypes.SQUID_INK, true, x, y, z, 10, 0.3, 0.3, 0.3, 0.01);

        if (meteor.age >= FALL_TICKS) {
            impact(player, meteor);
            METEORS.remove(player.getUUID());
        }
    }

    private static void impact(ServerPlayer player, Meteor meteor) {
        ServerLevel level = meteor.level;
        BlockPos center = meteor.target;

        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -3, -4), center.offset(4, 2, 4))) {
            double dx = pos.getX() - center.getX();
            double dy = (pos.getY() - center.getY()) * 1.4;
            double dz = pos.getZ() - center.getZ();
            BlockState state = level.getBlockState(pos);
            boolean breakable = state.getDestroySpeed(level, pos) >= 0 && level.getBlockEntity(pos) == null;
            if (breakable && dx * dx + dy * dy + dz * dz <= 16) {
                level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            }
        }

        BlockPos core = center.below(2);
        level.setBlockAndUpdate(core.below(), Blocks.BLACKSTONE.defaultBlockState());
        level.setBlockAndUpdate(core, Blocks.CRYING_OBSIDIAN.defaultBlockState());

        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER,
                core.getX() + 0.5, core.getY() + 1, core.getZ() + 0.5, 1, 0, 0, 0, 0);
        level.playSound(null, core, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 4.0F, 0.6F);
        data(player).putLong("simbiyotCore", core.asLong());
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        CompoundTag data = data(player);
        BlockPos pos = event.getPos();
        if (!data.contains("simbiyotCore") || data.getLong("simbiyotCore") != pos.asLong()) return;
        if (!player.level().getBlockState(pos).is(Blocks.CRYING_OBSIDIAN)) return;

        data.remove("simbiyotCore");
        data.putBoolean("simbiyotBonded", true);
        data.putInt("simbiyotTalk", 0);
        player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 80, 0));
        player.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 2.0F, 1.0F);
    }

    private static void tickSymbiote(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.getBoolean("simbiyotBonded")) return;

        int talk = data.getInt("simbiyotTalk");
        if (talk <= 200) {
            data.putInt("simbiyotTalk", talk + 1);
            if (talk == 20) say(player, "...sicak. Canli. Sonunda.");
            if (talk == 100) say(player, "Korkma. Artik yalniz degilsin.");
            if (talk == 200) say(player, "Biz artik BIRIZ.");
        }

        // Yapisma animasyonu: ilk 4 saniye govdeyi saran siyah sarmal
        if (talk < 80) {
            double angle = talk * 0.5;
            double height = talk / 80.0 * 2.0;
            for (int i = 0; i < 3; i++) {
                double a = angle + i * 2.094;
                player.serverLevel().sendParticles(ParticleTypes.SQUID_INK,
                        player.getX() + Math.cos(a) * 0.7, player.getY() + height,
                        player.getZ() + Math.sin(a) * 0.7, 3, 0.05, 0.05, 0.05, 0);
            }
        }

        if (player.tickCount % 40 == 0) {
            boost(player, MobEffects.MOVEMENT_SPEED);
            boost(player, MobEffects.DAMAGE_BOOST);
            boost(player, MobEffects.JUMP);
        }
    }

    private static void boost(ServerPlayer player, MobEffect effect) {
        player.addEffect(new MobEffectInstance(effect, 60, 0, false, false, true));
    }

    private static void say(ServerPlayer player, String text) {
        player.sendSystemMessage(Component.literal("[Simbiyot] ")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                .append(Component.literal(text).withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC)));
    }
}
