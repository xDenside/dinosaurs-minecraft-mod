package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Sound names; the recordings, subtitles and credits behind them come from tools/sounds/build_sounds.py. */
public final class ModSounds {
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, DinosaursMod.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TYRANNOSAURUS_AMBIENT = sound("tyrannosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TYRANNOSAURUS_SNIFF = sound("tyrannosaurus.sniff");
    public static final DeferredHolder<SoundEvent, SoundEvent> TYRANNOSAURUS_ROAR = sound("tyrannosaurus.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> TYRANNOSAURUS_BITE = sound("tyrannosaurus.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> TYRANNOSAURUS_HURT = sound("tyrannosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TYRANNOSAURUS_DEATH = sound("tyrannosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_AMBIENT = sound("triceratops.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_EAT = sound("triceratops.eat");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_DRINK = sound("triceratops.drink");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_WARN = sound("triceratops.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_GORE = sound("triceratops.gore");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_HURT = sound("triceratops.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRICERATOPS_DEATH = sound("triceratops.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> GIANT_STEP = sound("giant.step");
    public static final DeferredHolder<SoundEvent, SoundEvent> GIANT_CRASH = sound("giant.crash");

    public static final DeferredHolder<SoundEvent, SoundEvent> BRACHIOSAURUS_AMBIENT = sound("brachiosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRACHIOSAURUS_HURT = sound("brachiosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BRACHIOSAURUS_DEATH = sound("brachiosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_AMBIENT = sound("parasaurolophus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_WARN = sound("parasaurolophus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_HURT = sound("parasaurolophus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_DEATH = sound("parasaurolophus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_AMBIENT = sound("ankylosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_WARN = sound("ankylosaurus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_HURT = sound("ankylosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_DEATH = sound("ankylosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> VELOCIRAPTOR_AMBIENT = sound("velociraptor.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> VELOCIRAPTOR_CALL = sound("velociraptor.call");
    public static final DeferredHolder<SoundEvent, SoundEvent> VELOCIRAPTOR_BITE = sound("velociraptor.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> VELOCIRAPTOR_HURT = sound("velociraptor.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> VELOCIRAPTOR_DEATH = sound("velociraptor.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> PTERANODON_AMBIENT = sound("pteranodon.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PTERANODON_HURT = sound("pteranodon.hurt");

    /** Played by the biome files. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_DELTA = sound("air.delta");
    /** Played by the biome files. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_JUNGLE = sound("air.jungle");
    /** Played by the biome files. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_HIGHLANDS = sound("air.highlands");
    /** Played by the biome files. */
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_VOLCANO = sound("air.volcano");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(DinosaursMod.id(name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
