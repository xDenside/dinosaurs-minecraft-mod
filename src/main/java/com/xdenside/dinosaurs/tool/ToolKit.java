package com.xdenside.dinosaurs.tool;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.registry.ModItems;
import java.util.Map;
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

/** What the first tools and clothes are made of, and what the knife is good for. */
public final class ToolKit {
    public static final ToolMaterial BONE = new ToolMaterial(BlockTags.INCORRECT_FOR_STONE_TOOL, 180, 4, 1.5F, 12,
            net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("bone_tool_materials")));
    public static final ArmorMaterial HIDE = new ArmorMaterial(9,
            Map.of(ArmorType.BOOTS, 1, ArmorType.LEGGINGS, 3, ArmorType.CHESTPLATE, 4, ArmorType.HELMET, 2, ArmorType.BODY, 4), 14, SoundEvents.ARMOR_EQUIP_LEATHER, 0, 0,
            net.minecraft.tags.TagKey.create(Registries.ITEM, DinosaursMod.id("repairs_hide_clothing")), ResourceKey.create(EquipmentAssets.ROOT_ID, DinosaursMod.id("hide")));

    private ToolKit() {}

    /** Skinned with a claw knife, a dinosaur gives more hide and meat. */
    public static void onDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof DinosaurEntity dino && event.getSource().getDirectEntity() instanceof LivingEntity hunter && hunter.getMainHandItem().is(ModItems.CLAW_KNIFE.get())) {
            int more = 1 + dino.getRandom().nextInt(2) + (dino.getBbWidth() > 2 ? 1 : 0);
            for (ItemStack extra : new ItemStack[] {new ItemStack(ModItems.DINOSAUR_HIDE.get(), more), new ItemStack(ModItems.DINOSAUR_MEAT.get(), more)}) {
                event.getDrops().add(new ItemEntity(dino.level(), dino.getX(), dino.getY() + 0.5, dino.getZ(), extra));
            }
        }
    }
}
