package com.berbaer.simbiyot;

import net.minecraft.ChatFormatting;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Entity;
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

import java.util.UUID;

@Mod(SimbiyotMod.ID)
@Mod.EventBusSubscriber(modid = SimbiyotMod.ID)
public class SimbiyotMod {
    public static final String ID = "simbiyot";

    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    public static final RegistryObject<EntityType<MeteorEntity>> METEOR = ENTITIES.register("meteor",
            () -> EntityType.Builder.<MeteorEntity>of(MeteorEntity::new, MobCategory.MISC)
                    .sized(2.0F, 2.0F).clientTrackingRange(10).updateInterval(1).build("meteor"));
    public static final RegistryObject<EntityType<CreatureEntity>> CREATURE = ENTITIES.register("creature",
            () -> EntityType.Builder.<CreatureEntity>of(CreatureEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(1).build("creature"));

    public static final RegistryObject<EntityType<StrikeEntity>> STRIKE = ENTITIES.register("strike",
            () -> EntityType.Builder.<StrikeEntity>of(StrikeEntity::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F).clientTrackingRange(8).updateInterval(1).build("strike"));

    public SimbiyotMod() {
        Network.register();
        ENTITIES.register(FMLJavaModLoadingContext.get().getModEventBus());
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
                        }))
                .then(Commands.literal("sifirla")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            CompoundTag data = data(context.getSource().getPlayerOrException());
                            data.remove("simbiyotBonded");
                            data.remove("simbiyotCore");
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

        MeteorEntity meteor = new MeteorEntity(METEOR.get(), level);
        meteor.setPos(x + 0.5, y, z + 0.5);
        meteor.setOwner(player.getUUID());
        level.addFreshEntity(meteor);
        player.sendSystemMessage(Component.literal("Gokyuzunde bir sey parliyor...")
                .withStyle(ChatFormatting.GRAY));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        tickSymbiote(player);
    }

    static void impact(ServerLevel level, MeteorEntity meteor, UUID owner) {
        BlockPos center = meteor.blockPosition();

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
        // Meteor kraterin kenarinda kalir, yaratik cekirdegin ustunde bekler
        meteor.setPos(center.getX() + 2.7, center.getY() - 2, center.getZ() + 0.5);
        CreatureEntity creature = new CreatureEntity(CREATURE.get(), level);
        creature.setPos(core.getX() + 0.5, core.getY() + 1, core.getZ() + 0.5);
        level.addFreshEntity(creature);

        ServerPlayer player = owner == null ? null : level.getServer().getPlayerList().getPlayer(owner);
        if (player != null) data(player).putLong("simbiyotCore", core.asLong());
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
        data.putInt("simbiyotTalk", -CreatureEntity.BIND_TICKS);
        player.serverLevel().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        ServerLevel level = player.serverLevel();
        level.getEntitiesOfClass(CreatureEntity.class, new AABB(pos).inflate(3), c -> !c.isBinding())
                .forEach(Entity::discard);
        CreatureEntity creature = new CreatureEntity(CREATURE.get(), level);
        creature.setPos(player.getX(), player.getY(), player.getZ());
        creature.setOwnerId(player.getId());
        level.addFreshEntity(creature);
        // Animasyon boyunca oyuncu yerinde durur
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CreatureEntity.BIND_TICKS, 6, false, false, false));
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

        if (talk < 0) return;

        if (player.tickCount % 40 == 0) {
            boost(player, MobEffects.MOVEMENT_SPEED);
            boost(player, MobEffects.DAMAGE_BOOST);
            boost(player, MobEffects.JUMP);
        }
    }

    static void attack(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.getBoolean("simbiyotBonded") || data.getInt("simbiyotTalk") < 0
                || player.isSpectator() || !player.getMainHandItem().isEmpty()) return;

        long now = player.level().getGameTime();
        long last = data.getLong("simbiyotLast");
        int previous = data.getInt("simbiyotCombo");
        // Balyozdan sonra daha uzun bekleme
        if (now >= last && now - last < (previous == 2 ? 14 : 7)) return;
        int move = now >= last && now - last < 30 ? (previous + 1) % 3 : 0;
        data.putLong("simbiyotLast", now);
        data.putInt("simbiyotCombo", move);

        StrikeEntity strike = new StrikeEntity(STRIKE.get(), player.serverLevel());
        strike.setPos(player.getX(), player.getY(), player.getZ());
        strike.setup(player.getId(), move);
        player.serverLevel().addFreshEntity(strike);
        player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_ATTACK, SoundSource.PLAYERS,
                1.0F, 0.6F + move * 0.1F);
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
