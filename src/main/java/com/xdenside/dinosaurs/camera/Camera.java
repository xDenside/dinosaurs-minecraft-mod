package com.xdenside.dinosaurs.camera;

import com.xdenside.dinosaurs.DinosaursMod;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The field camera and the photographs it makes. */
public final class Camera {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DinosaursMod.MOD_ID);

    public static final DeferredItem<FieldCameraItem> FIELD_CAMERA = ITEMS.registerItem("field_camera",
            props -> new FieldCameraItem(hint(props, "field_camera", 2).stacksTo(1)));
    public static final DeferredItem<Item> PHOTOGRAPH = ITEMS.registerItem("photograph", props -> new Item(props.stacksTo(16)));

    private Camera() {}

    private static Item.Properties hint(Item.Properties props, String name, int lines) {
        return props.component(DataComponents.LORE, new ItemLore(IntStream.rangeClosed(1, lines).<Component>mapToObj(line ->
                Component.translatable("hint.dinosaurs." + name + "." + line).withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY))).toList()));
    }

    /** For the creative tab. */
    public static List<DeferredItem<? extends Item>> items() {
        return List.of(FIELD_CAMERA);
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
