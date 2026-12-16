package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** What the camp dishes leave behind: a warm belly against the cold, and a sure seat that lets a mount stretch out. */
public final class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, DinosaursMod.MOD_ID);

    /** Counts against the cold like standing by a fire. */
    public static final DeferredHolder<MobEffect, MobEffect> WARM_BELLY = EFFECTS.register("warm_belly", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xE0782E));
    /** Whatever its rider eats this, a mount runs a little faster. */
    public static final DeferredHolder<MobEffect, MobEffect> SURE_SEAT = EFFECTS.register("sure_seat", () -> new Plain(MobEffectCategory.BENEFICIAL, 0xA9744A));

    /** Riding faster with the sure seat. */
    public static final float SURE_SEAT_PACE = 1.15F;

    private ModEffects() {}

    /** How much faster a mount goes for this rider. */
    public static float pace(net.minecraft.world.entity.player.Player rider) {
        return rider.hasEffect(SURE_SEAT) ? SURE_SEAT_PACE : 1;
    }

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }

    private static final class Plain extends MobEffect {
        Plain(MobEffectCategory category, int color) {
            super(category, color);
        }
    }
}
