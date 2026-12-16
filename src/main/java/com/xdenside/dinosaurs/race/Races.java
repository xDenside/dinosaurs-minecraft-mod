package com.xdenside.dinosaurs.race;

import com.xdenside.dinosaurs.DinosaursMod;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Races the two of you set up yourselves: flags that number themselves as you put them down, and a start post that
 * counts you in, shows the way to the next flag and keeps the best times. On a mount or on foot.
 */
public final class Races {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DinosaursMod.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DinosaursMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DinosaursMod.MOD_ID);

    public static final DeferredBlock<RaceFlagBlock> RACE_FLAG = BLOCKS.registerBlock("race_flag", RaceFlagBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.5F).sound(SoundType.WOOD).noOcclusion().noCollision()
                    .pushReaction(PushReaction.POPPED).ignitedByLava());
    public static final DeferredBlock<StartPostBlock> START_POST = BLOCKS.registerBlock("start_post", StartPostBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F, 3).sound(SoundType.WOOD).noOcclusion().ignitedByLava());

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<StartPostBlock.Post>> START_POST_ENTITY = BLOCK_ENTITIES.register("start_post",
            () -> new BlockEntityType<>(StartPostBlock.Post::new, START_POST.get()));

    public static final DeferredItem<BlockItem> RACE_FLAG_ITEM = ITEMS.registerSimpleBlockItem("race_flag", RACE_FLAG, props -> hint(props, "race_flag", 2));
    public static final DeferredItem<BlockItem> START_POST_ITEM = ITEMS.registerSimpleBlockItem("start_post", START_POST, props -> hint(props, "start_post", 2));

    private Races() {}

    private static Item.Properties hint(Item.Properties props, String name, int lines) {
        return props.component(DataComponents.LORE, new ItemLore(IntStream.rangeClosed(1, lines).<Component>mapToObj(line ->
                Component.translatable("hint.dinosaurs." + name + "." + line).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
    }

    /** For the creative tab. */
    public static List<DeferredItem<? extends Item>> items() {
        return List.of(START_POST_ITEM, RACE_FLAG_ITEM);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, event -> Racing.tick(event.getServer()));
    }
}
