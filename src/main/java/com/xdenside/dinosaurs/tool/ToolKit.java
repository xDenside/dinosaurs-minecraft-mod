package com.xdenside.dinosaurs.tool;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.registry.ModItems;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;

/** What the tools and clothes are made of, what the knife is good for and what the far lands' animals leave behind. */
public final class ToolKit {
    public static final ToolMaterial BONE = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 180, 4, 1.5F, 12,
            net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("bone_tool_materials")));
    public static final ArmorMaterial HIDE = new ArmorMaterial(9,
            Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 3, ArmorType.CHESTPLATE, 4, ArmorType.HELMET, 2, ArmorType.BODY, 4), 14, SoundEvents.ARMOR_EQUIP_LEATHER, 0, 0,
            net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("repairs_hide_clothing")), ResourceKey.create(EquipmentAssets.ROOT_ID, DinosaursMod.id("hide")));

    /** Close to iron, but it does not mine like iron. */
    public static final ToolMaterial TOOTH = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 230, 5.5F, 1.8F, 14,
            net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("tooth_tool_materials")));
    public static final ArmorMaterial FUR = new ArmorMaterial(12,
            Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 3, ArmorType.CHESTPLATE, 5, ArmorType.HELMET, 2, ArmorType.BODY, 5), 14, SoundEvents.ARMOR_EQUIP_LEATHER, 0, 0,
            net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("repairs_fur_clothing")), ResourceKey.create(EquipmentAssets.ROOT_ID, DinosaursMod.id("fur")));
    /** Uses of a plate shield; the wooden one has 336. */
    public static final int SHIELD_USES = 520;

    private ToolKit() {}

    /** Blocks like a wooden shield, lasts longer and takes less of a beating from each blow. */
    public static Item.Properties shield(Item.Properties props) {
        return props.durability(SHIELD_USES).repairable(net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("repairs_plate_shield"))).equippableUnswappable(EquipmentSlot.OFFHAND)
                .delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.25F, 1.0F,
                        List.of(new BlocksAttacks.DamageReduction(90.0F, Optional.empty(), 0.0F, 1.0F)),
                        new BlocksAttacks.ItemDamageFunction(3.0F, 1.0F, 0.75F),
                        Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK)));
    }

    /** What a grown one leaves besides hide, bone and meat, whatever killed it. */
    public static ItemStack trophy(DinosaurEntity dino) {
        var random = dino.getRandom();
        if (dino instanceof CompanionEntity companion && companion.young()) {
            return ItemStack.EMPTY;
        }
        if (dino.species() == Species.STEGOSAURUS) {
            return new ItemStack(ModItems.STEGOSAURUS_PLATE.get(), random.nextFloat() < 0.25F ? 2 : 1);
        }
        if (dino.species() == Species.ALLOSAURUS) {
            return new ItemStack(ModItems.ALLOSAURUS_TOOTH.get(), 1 + random.nextInt(2));
        }
        if (dino.species() == Species.PACHYRHINOSAURUS) {
            return new ItemStack(ModItems.SHAGGY_FUR.get(), 1 + random.nextInt(3));
        }
        return ItemStack.EMPTY;
    }

    /** Skinned with a claw knife, a dinosaur gives more hide and meat. */
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof DinosaurEntity dino) {
            ItemStack trophy = trophy(dino);
            if (!trophy.isEmpty()) {
                event.getDrops().add(new ItemEntity(dino.level(), dino.getX(), dino.getY() + 0.5, dino.getZ(), trophy));
            }
        }
        if (event.getEntity() instanceof DinosaurEntity dino && event.getSource().getDirectEntity() instanceof LivingEntity hunter && hunter.getMainHandItem().is(ModItems.CLAW_KNIFE.get())) {
            int more = 1 + dino.getRandom().nextInt(2) + (dino.getBbWidth() > 2 ? 1 : 0);
            for (ItemStack extra : new ItemStack[] {new ItemStack(ModItems.DINOSAUR_HIDE.get(), more), new ItemStack(ModItems.DINOSAUR_MEAT.get(), more)}) {
                event.getDrops().add(new ItemEntity(dino.level(), dino.getX(), dino.getY() + 0.5, dino.getZ(), extra));
            }
        }
    }
}
