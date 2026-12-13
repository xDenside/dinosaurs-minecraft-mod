package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, DinosaursMod.MOD_ID);

    /** Slow white banks of mist. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIST = PARTICLES.register("mist", () -> new SimpleParticleType(false));
    /** House-sized clouds that climb out of a crater. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> VOLCANO_SMOKE = PARTICLES.register("volcano_smoke", () -> new SimpleParticleType(true));
    /** Bright specks hanging in the air. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> POLLEN = PARTICLES.register("pollen", () -> new SimpleParticleType(false));

    private ModParticles() {}

    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
