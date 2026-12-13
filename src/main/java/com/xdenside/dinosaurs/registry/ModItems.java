package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.MountStyle;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.journal.JournalItem;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DinosaursMod.MOD_ID);

    private static final Map<DinosaurSpecies, DeferredItem<SpawnEggItem>> EGGS = new LinkedHashMap<>();
    /** A spawn egg per species, generated from the species list. */
    public static final Map<DinosaurSpecies, DeferredItem<SpawnEggItem>> SPAWN_EGGS = Collections.unmodifiableMap(EGGS);

    static {
        ModEntities.DINOSAURS.forEach((species, type) -> EGGS.put(species,
                ITEMS.registerItem(species.id() + "_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(type.get())))));
    }

    static {
        ModBlocks.BLOCKS.getEntries().forEach(block ->
                ITEMS.registerSimpleBlockItem(block.getId().getPath(), block, props -> ModBlocks.EGGS.containsValue(block) ? hint(props, "egg", 2)
                        : block == ModBlocks.TROUGH || block == ModBlocks.NEST_BED ? hint(props, block.getId().getPath(), 2) : props));
    }

    public static final DeferredItem<Item> DINOSAUR_HIDE = ITEMS.registerSimpleItem("dinosaur_hide");
    public static final DeferredItem<Item> DINOSAUR_MEAT = ITEMS.registerSimpleItem("dinosaur_meat",
            props -> props.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> COOKED_DINOSAUR_MEAT = ITEMS.registerSimpleItem("cooked_dinosaur_meat",
            props -> props.food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F).build()));

    // Brushed out of the mud beside a tar pit.
    public static final DeferredItem<Item> AMMONITE_FOSSIL = ITEMS.registerSimpleItem("ammonite_fossil");
    public static final DeferredItem<Item> FOSSIL_TOOTH = ITEMS.registerSimpleItem("fossil_tooth");
    public static final DeferredItem<Item> INSECT_AMBER = ITEMS.registerSimpleItem("insect_amber");

    public static final DeferredItem<JournalItem> FIELD_JOURNAL = ITEMS.registerItem("field_journal", props -> new JournalItem(hint(props, "field_journal", 2).stacksTo(1)));

    private static final Map<DinosaurSpecies, DeferredItem<Item>> ALL_SADDLES = new LinkedHashMap<>();
    public static final Map<DinosaurSpecies, DeferredItem<Item>> SADDLES = Collections.unmodifiableMap(ALL_SADDLES);

    static {
        ModEntities.DINOSAURS.keySet().stream().filter(species -> MountStyle.carries(species) || species == Species.PTERANODON || species == Species.TYRANNOSAURUS).forEach(species -> {
            String name = species.id() + "_saddle";
            ALL_SADDLES.put(species, ITEMS.registerItem(name, props -> new Item(hint(props, name, 3).stacksTo(1))));
        });
    }

    public static final DeferredItem<Item> TRICERATOPS_SADDLE = SADDLES.get(Species.TRICERATOPS);

    /** Grey lines under the name that say what to do with it. */
    private static Item.Properties hint(Item.Properties props, String name, int lines) {
        return props.component(DataComponents.LORE, new ItemLore(IntStream.rangeClosed(1, lines).<Component>mapToObj(line ->
                Component.translatable("hint.dinosaurs." + name + "." + line).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
    }

    private ModItems() {}

    /** Everything the mod adds, for the creative tab. */
    public static java.util.Collection<? extends java.util.function.Supplier<? extends net.minecraft.world.item.Item>> all() {
        return ITEMS.getEntries();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
