package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The world feeling alive: small life ({@link MeganeuraEntity}, {@link ZalambdalestesEntity}, placed by {@link Critters}),
 * fresh tracks ({@link Tracks}, {@link TrackBlock}) and volcanic eruptions ({@link Eruption}, {@link LavaBomb}). Registers
 * its own entity types and block, so the shared registries stay as they are. Client side: {@code client/life/LifeClient}.
 */
public final class Life {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, DinosaursMod.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DinosaursMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MeganeuraEntity>> MEGANEURA = ENTITY_TYPES.register("meganeura", () ->
            EntityType.Builder.<MeganeuraEntity>of(MeganeuraEntity::new, MobCategory.AMBIENT).sized(0.6F, 0.25F).eyeHeight(0.12F).clientTrackingRange(8)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("meganeura"))));
    public static final DeferredHolder<EntityType<?>, EntityType<ZalambdalestesEntity>> ZALAMBDALESTES = ENTITY_TYPES.register("zalambdalestes", () ->
            EntityType.Builder.<ZalambdalestesEntity>of(ZalambdalestesEntity::new, MobCategory.AMBIENT).sized(0.3F, 0.25F).eyeHeight(0.18F).clientTrackingRange(6)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("zalambdalestes"))));
    public static final DeferredHolder<EntityType<?>, EntityType<LavaBomb>> LAVA_BOMB = ENTITY_TYPES.register("lava_bomb", () ->
            EntityType.Builder.<LavaBomb>of(LavaBomb::new, MobCategory.MISC).noLootTable().sized(0.7F, 0.7F).clientTrackingRange(16).updateInterval(2)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("lava_bomb"))));

    public static final DeferredBlock<TrackBlock> TRACK = BLOCKS.registerBlock("track", TrackBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.NONE).replaceable().noCollision().noOcclusion().instabreak().noLootTable()
                    .sound(SoundType.GRAVEL).pushReaction(PushReaction.POPPED));

    private Life() {}

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener(EntityAttributeCreationEvent.class, event -> {
            event.put(MEGANEURA.get(), MeganeuraEntity.createAttributes().build());
            event.put(ZALAMBDALESTES.get(), ZalambdalestesEntity.createAttributes().build());
        });
        modBus.addListener(EruptionSync::register);
        NeoForge.EVENT_BUS.addListener(Critters::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Tracks::onEntityTick);
        NeoForge.EVENT_BUS.addListener(Tracks::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Tracks::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Eruption::onLevelTick);
        NeoForge.EVENT_BUS.addListener(Eruption::onLevelUnload);
        NeoForge.EVENT_BUS.addListener(Life::commands);
    }

    /** {@code /dinosaurs erupt} wakes the nearest volcano (within 2000 blocks), {@code /dinosaurs erupt stop} quiets it. */
    private static void commands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("dinosaurs").requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(Commands.literal("erupt")
                        .executes(context -> {
                            var source = context.getSource();
                            var crater = Eruption.nearest(source.getServer().overworld(), source.getPosition(), 2000);
                            if (crater.isEmpty()) {
                                source.sendFailure(Component.translatable("commands.dinosaurs.erupt.none"));
                                return 0;
                            }
                            Eruption.start(source.getServer().overworld(), crater.get());
                            source.sendSuccess(() -> Component.translatable("commands.dinosaurs.erupt.started", (int) crater.get().x(), (int) crater.get().z()), true);
                            return 1;
                        })
                        .then(Commands.literal("stop").executes(context -> {
                            Eruption.stop(context.getSource().getServer().overworld());
                            return 1;
                        }))));
    }
}
