package com.xdenside.dinosaurs.ranch;

import com.xdenside.dinosaurs.DinosaursMod;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Things to build for a ranch and a hatchery: incubator, heat lamp, fossil lab, the wide paddock gate, the hitching post
 * and the dugout canoe. Kept in their own registers so the shared ones stay as they were.
 */
public final class Ranch {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DinosaursMod.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DinosaursMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DinosaursMod.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, DinosaursMod.MOD_ID);

    public static final DeferredBlock<IncubatorBlock> INCUBATOR = BLOCKS.registerBlock("incubator", IncubatorBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.2F).sound(SoundType.WOOD).noOcclusion().lightLevel(state -> state.getValue(IncubatorBlock.EGG) > 0 ? 7 : 0));
    public static final DeferredBlock<HeatLampBlock> HEAT_LAMP = BLOCKS.registerBlock("heat_lamp", HeatLampBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5F).sound(SoundType.LANTERN).noOcclusion().lightLevel(state -> 13)
                    .pushReaction(PushReaction.POPPED));
    public static final DeferredBlock<FossilLabBlock> FOSSIL_LAB = BLOCKS.registerBlock("fossil_lab", FossilLabBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.8F).sound(SoundType.WOOD).noOcclusion());
    public static final DeferredBlock<PaddockGateBlock> PADDOCK_GATE = BLOCKS.registerBlock("paddock_gate", PaddockGateBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.6F, 3).sound(SoundType.WOOD).noOcclusion().ignitedByLava()
                    .pushReaction(PushReaction.IMMOVEABLE));
    public static final DeferredBlock<HitchingPostBlock> HITCHING_POST = BLOCKS.registerBlock("hitching_post", HitchingPostBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.6F, 3).sound(SoundType.WOOD).noOcclusion().ignitedByLava());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<IncubatorBlockEntity>> INCUBATOR_ENTITY = BLOCK_ENTITIES.register("incubator",
            () -> new BlockEntityType<>(IncubatorBlockEntity::new, INCUBATOR.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FossilLabBlockEntity>> FOSSIL_LAB_ENTITY = BLOCK_ENTITIES.register("fossil_lab",
            () -> new BlockEntityType<>(FossilLabBlockEntity::new, FOSSIL_LAB.get()));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<HitchingPostBlock.Post>> HITCHING_POST_ENTITY = BLOCK_ENTITIES.register("hitching_post",
            () -> new BlockEntityType<>(HitchingPostBlock.Post::new, HITCHING_POST.get()));

    public static final DeferredHolder<EntityType<?>, EntityType<CanoeEntity>> CANOE = ENTITIES.register("dugout_canoe", () ->
            EntityType.Builder.<CanoeEntity>of(CanoeEntity::new, MobCategory.MISC).noLootTable().sized(1.6F, 0.6F).eyeHeight(0.5F).clientTrackingRange(10)
                    .build(ResourceKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("dugout_canoe"))));

    public static final DeferredItem<net.minecraft.world.item.BlockItem> INCUBATOR_ITEM = ITEMS.registerSimpleBlockItem("incubator", INCUBATOR, props -> hint(props, "incubator", 2));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> HEAT_LAMP_ITEM = ITEMS.registerSimpleBlockItem("heat_lamp", HEAT_LAMP, props -> hint(props, "heat_lamp", 1));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> FOSSIL_LAB_ITEM = ITEMS.registerSimpleBlockItem("fossil_lab", FOSSIL_LAB, props -> hint(props, "fossil_lab", 2));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> PADDOCK_GATE_ITEM = ITEMS.registerSimpleBlockItem("paddock_gate", PADDOCK_GATE, props -> hint(props, "paddock_gate", 1));
    public static final DeferredItem<net.minecraft.world.item.BlockItem> HITCHING_POST_ITEM = ITEMS.registerSimpleBlockItem("hitching_post", HITCHING_POST, props -> hint(props, "hitching_post", 2));
    public static final DeferredItem<BoatItem> CANOE_ITEM = ITEMS.registerItem("dugout_canoe", props -> new BoatItem(CANOE.get(), hint(props, "dugout_canoe", 2).stacksTo(1)));

    private Ranch() {}

    /** Grey lines under the name that say what to do with it. */
    private static Item.Properties hint(Item.Properties props, String name, int lines) {
        return props.component(DataComponents.LORE, new ItemLore(IntStream.rangeClosed(1, lines).<Component>mapToObj(line ->
                Component.translatable("hint.dinosaurs." + name + "." + line).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
    }

    /** Into the player's inventory, or at their feet when it is full. */
    static void give(net.minecraft.world.entity.player.Player player, net.minecraft.world.item.ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.spawnAtLocation((net.minecraft.server.level.ServerLevel) player.level(), stack);
        }
    }

    /** For the creative tab. */
    public static List<DeferredItem<? extends Item>> items() {
        return List.of(INCUBATOR_ITEM, HEAT_LAMP_ITEM, FOSSIL_LAB_ITEM, PADDOCK_GATE_ITEM, HITCHING_POST_ITEM, CANOE_ITEM);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        ENTITIES.register(modBus);
    }
}
