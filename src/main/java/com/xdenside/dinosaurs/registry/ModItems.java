package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.MountStyle;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.journal.JournalItem;
import com.xdenside.dinosaurs.tool.SlingItem;
import com.xdenside.dinosaurs.tool.ToolKit;
import com.xdenside.dinosaurs.tool.WhistleItem;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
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
                        : block == ModBlocks.TROUGH || block == ModBlocks.NEST_BED ? hint(props, block.getId().getPath(), 2)
                        : block.getId().getPath().startsWith("fossil_") ? hint(props, "fossil", 1) : props));
    }

    public static final DeferredItem<Item> DINOSAUR_HIDE = ITEMS.registerSimpleItem("dinosaur_hide");
    public static final DeferredItem<Item> DINOSAUR_MEAT = ITEMS.registerSimpleItem("dinosaur_meat",
            props -> props.food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build()));
    public static final DeferredItem<Item> COOKED_DINOSAUR_MEAT = ITEMS.registerSimpleItem("cooked_dinosaur_meat",
            props -> props.food(new FoodProperties.Builder().nutrition(9).saturationModifier(0.8F).build()));
    // camp dishes: a little food and a while of something useful
    public static final DeferredItem<Item> FERN_STEW = ITEMS.registerSimpleItem("fern_stew", props -> hint(props, "fern_stew", 1).stacksTo(1)
            .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7F).build(), dish(effect(ModEffects.WARM_BELLY, 4800)))
            .usingConvertsTo(net.minecraft.world.item.Items.BOWL));
    public static final DeferredItem<Item> EMBER_STEW = ITEMS.registerSimpleItem("ember_stew", props -> hint(props, "ember_stew", 1).stacksTo(1)
            .food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.7F).build(),
                    dish(effect(net.minecraft.world.effect.MobEffects.FIRE_RESISTANCE, 3600), effect(ModEffects.WARM_BELLY, 3600)))
            .usingConvertsTo(net.minecraft.world.item.Items.BOWL));
    public static final DeferredItem<Item> GINKGO_TEA = ITEMS.registerSimpleItem("ginkgo_tea", props -> hint(props, "ginkgo_tea", 1).stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.2F).alwaysEdible().build(),
                    net.minecraft.world.item.component.Consumables.defaultDrink()
                            .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(effect(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 4800))).build())
            .usingConvertsTo(net.minecraft.world.item.Items.GLASS_BOTTLE));
    public static final DeferredItem<Item> TRAIL_JERKY = ITEMS.registerSimpleItem("trail_jerky", props -> hint(props, "trail_jerky", 1)
            .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().build(),
                    net.minecraft.world.item.component.Consumables.defaultFood().consumeSeconds(0.8F)
                            .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(effect(ModEffects.SURE_SEAT, 6000))).build()));

    private static net.minecraft.world.effect.MobEffectInstance effect(net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect> what, int ticks) {
        return new net.minecraft.world.effect.MobEffectInstance(what, ticks);
    }

    private static net.minecraft.world.item.component.Consumable dish(net.minecraft.world.effect.MobEffectInstance... effects) {
        return net.minecraft.world.item.component.Consumables.defaultFood()
                .onConsume(new net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect(java.util.List.of(effects))).build();
    }

    // Brushed out of the mud beside a tar pit.
    public static final DeferredItem<Item> AMMONITE_FOSSIL = ITEMS.registerSimpleItem("ammonite_fossil");
    public static final DeferredItem<Item> FOSSIL_TOOTH = ITEMS.registerSimpleItem("fossil_tooth");
    public static final DeferredItem<Item> INSECT_AMBER = ITEMS.registerSimpleItem("insect_amber");

    public static final DeferredItem<JournalItem> FIELD_JOURNAL = ITEMS.registerItem("field_journal", props -> new JournalItem(hint(props, "field_journal", 2).stacksTo(1)));

    // First tools
    public static final DeferredItem<Item> DINOSAUR_CLAW = ITEMS.registerSimpleItem("dinosaur_claw");
    public static final DeferredItem<Item> BONE_SPEAR = ITEMS.registerSimpleItem("bone_spear",
            props -> hint(props, "bone_spear", 2).spear(ToolKit.BONE, 0.8F, 0.95F, 0.65F, 4.5F, 13, 9, 5.1F, 13.75F, 4.6F));
    public static final DeferredItem<Item> CLAW_KNIFE = ITEMS.registerSimpleItem("claw_knife", props -> hint(props, "claw_knife", 2).sword(ToolKit.BONE, 1.5F, -1.6F));
    public static final DeferredItem<Item> DINOSAUR_ARMOUR = ITEMS.registerItem("dinosaur_armour", props -> new Item(hint(props, "dinosaur_armour", 3).stacksTo(1)));
    public static final DeferredItem<Item> SADDLEBAGS = ITEMS.registerItem("saddlebags", props -> new Item(hint(props, "saddlebags", 3).stacksTo(1)));
    /** Pulled from the jaw of an alpha: nothing to make, only something to show. */
    public static final DeferredItem<Item> ALPHA_TOOTH = ITEMS.registerItem("alpha_tooth", props -> new Item(hint(props, "alpha_tooth", 2).rarity(net.minecraft.world.item.Rarity.RARE)));
    public static final DeferredItem<com.xdenside.dinosaurs.cart.CartItem> DINOSAUR_CART = ITEMS.registerItem("dinosaur_cart", props -> new com.xdenside.dinosaurs.cart.CartItem(hint(props, "dinosaur_cart", 3).stacksTo(1)));
    public static final DeferredItem<SlingItem> SLING = ITEMS.registerItem("sling", props -> new SlingItem(hint(props, "sling", 3).durability(160)));
    public static final DeferredItem<WhistleItem> BONE_WHISTLE = ITEMS.registerItem("bone_whistle", props -> new WhistleItem(hint(props, "bone_whistle", 2).stacksTo(1)));

    // Clothes
    public static final DeferredItem<Item> HIDE_HOOD = clothing("hide_hood", ArmorType.HELMET);
    public static final DeferredItem<Item> HIDE_COAT = clothing("hide_coat", ArmorType.CHESTPLATE);
    public static final DeferredItem<Item> HIDE_TROUSERS = clothing("hide_trousers", ArmorType.LEGGINGS);
    public static final DeferredItem<Item> HIDE_BOOTS = clothing("hide_boots", ArmorType.BOOTS);
    public static final DeferredItem<Item> LEAF_HAT = ITEMS.registerSimpleItem("leaf_hat", props -> hint(props, "leaf_hat", 1).stacksTo(1)
            .component(DataComponents.EQUIPPABLE, Equippable.builder(EquipmentSlot.HEAD).setEquipSound(SoundEvents.ARMOR_EQUIP_LEATHER).setDamageOnHurt(false).build()));

    // Trophies of the far lands, and what they make
    public static final DeferredItem<Item> STEGOSAURUS_PLATE = ITEMS.registerSimpleItem("stegosaurus_plate");
    public static final DeferredItem<Item> ALLOSAURUS_TOOTH = ITEMS.registerSimpleItem("allosaurus_tooth");
    public static final DeferredItem<Item> SHAGGY_FUR = ITEMS.registerSimpleItem("shaggy_fur");
    // A ShieldItem, so the game holds it up like a shield in first person.
    public static final DeferredItem<net.minecraft.world.item.ShieldItem> PLATE_SHIELD = ITEMS.registerItem("plate_shield", props -> new net.minecraft.world.item.ShieldItem(ToolKit.shield(hint(props, "plate_shield", 2))));
    public static final DeferredItem<Item> TOOTH_AXE = ITEMS.registerSimpleItem("tooth_axe", props -> hint(props, "tooth_axe", 2).axe(ToolKit.TOOTH, 6.2F, -3.0F));
    public static final DeferredItem<Item> FUR_COAT = ITEMS.registerSimpleItem("fur_coat", props -> hint(props, "fur_coat", 2).humanoidArmor(ToolKit.FUR, ArmorType.CHESTPLATE));

    private static DeferredItem<Item> clothing(String name, ArmorType type) {
        return ITEMS.registerSimpleItem(name, props -> hint(props, "hide_clothing", 1).humanoidArmor(ToolKit.HIDE, type));
    }

    /** One saddle for every kind: on the animal it takes the shape that kind needs (seats, deck, baskets). */
    public static final DeferredItem<Item> DINOSAUR_SADDLE = ITEMS.registerItem("dinosaur_saddle", props -> new Item(hint(props, "dinosaur_saddle", 3).stacksTo(1)));

    private static final Map<DinosaurSpecies, DeferredItem<Item>> ALL_SADDLES = new LinkedHashMap<>();
    /** The old saddles, one per kind: no longer made and not in the creative tab, but one from an older world still fits its animal. */
    public static final Map<DinosaurSpecies, DeferredItem<Item>> SADDLES = Collections.unmodifiableMap(ALL_SADDLES);

    /** The kinds that can wear a saddle. */
    public static boolean rideable(DinosaurSpecies species) {
        return MountStyle.carries(species) || species == Species.PTERANODON || species == Species.QUETZALCOATLUS || species == Species.PLESIOSAURUS
                || species.behaviorClass() == com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass.APEX_PREDATOR && species != Species.SARCOSUCHUS      // nobody rides a crocodile
                || species == Species.DEINONYCHUS;
    }

    static {
        ModEntities.DINOSAURS.keySet().stream().filter(species -> rideable(species) && species != Species.DIPLODOCUS && species != Species.PLESIOSAURUS
                && species != Species.SPINOSAURUS && species != Species.QUETZALCOATLUS && species != Species.PACHYCEPHALOSAURUS && species != Species.THERIZINOSAURUS
                && species != Species.IGUANODON && species != Species.DEINONYCHUS).forEach(species -> {
            String name = species.id() + "_saddle";
            ALL_SADDLES.put(species, ITEMS.registerItem(name, props -> new Item(hint(props, name, 3).stacksTo(1))));
        });
    }

    public static final DeferredItem<Item> TRICERATOPS_SADDLE = SADDLES.get(Species.TRICERATOPS);

    /** Brushes fossils out of the rock, and anything the game's own brush brushes. */
    public static final DeferredItem<com.xdenside.dinosaurs.fossil.BoneBrushItem> BONE_BRUSH = ITEMS.registerItem("bone_brush",
            props -> new com.xdenside.dinosaurs.fossil.BoneBrushItem(hint(props, "bone_brush", 2).durability(96)));
    /** Found at the old digs: read it and it turns into a map with a red cross where a fossil skull lies. */
    public static final DeferredItem<com.xdenside.dinosaurs.fossil.FossilMapItem> FOSSIL_MAP = ITEMS.registerItem("fossil_map",
            props -> new com.xdenside.dinosaurs.fossil.FossilMapItem(hint(props, "fossil_map", 2)));

    /** Grey lines under the name that say what to do with it. */
    private static Item.Properties hint(Item.Properties props, String name, int lines) {
        return props.component(DataComponents.LORE, new ItemLore(IntStream.rangeClosed(1, lines).<Component>mapToObj(line ->
                Component.translatable("hint.dinosaurs." + name + "." + line).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
    }

    private ModItems() {}

    /** Everything the mod adds, for the creative tab. */
    /** Everything for the creative tab, without the old saddles. */
    public static java.util.Collection<? extends java.util.function.Supplier<? extends net.minecraft.world.item.Item>> all() {
        return ITEMS.getEntries().stream().filter(item -> !ALL_SADDLES.containsValue(item)).toList();
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
