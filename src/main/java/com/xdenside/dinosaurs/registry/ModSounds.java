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

    public static final DeferredHolder<SoundEvent, SoundEvent> GALLIMIMUS_AMBIENT = sound("gallimimus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALLIMIMUS_WARN = sound("gallimimus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALLIMIMUS_HURT = sound("gallimimus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> GALLIMIMUS_DEATH = sound("gallimimus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_AMBIENT = sound("parasaurolophus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_WARN = sound("parasaurolophus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_HURT = sound("parasaurolophus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PARASAUROLOPHUS_DEATH = sound("parasaurolophus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_AMBIENT = sound("ankylosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_WARN = sound("ankylosaurus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_HURT = sound("ankylosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ANKYLOSAURUS_DEATH = sound("ankylosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> DIPLODOCUS_AMBIENT = sound("diplodocus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIPLODOCUS_HURT = sound("diplodocus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DIPLODOCUS_DEATH = sound("diplodocus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINOSAURUS_ROAR = sound("spinosaurus.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINOSAURUS_AMBIENT = sound("spinosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINOSAURUS_HURT = sound("spinosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPINOSAURUS_DEATH = sound("spinosaurus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUETZALCOATLUS_AMBIENT = sound("quetzalcoatlus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUETZALCOATLUS_HURT = sound("quetzalcoatlus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICHTHYOSAURUS_AMBIENT = sound("ichthyosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ICHTHYOSAURUS_HURT = sound("ichthyosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHELON_AMBIENT = sound("archelon.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHELON_HURT = sound("archelon.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPSOGNATHUS_AMBIENT = sound("compsognathus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPSOGNATHUS_WARN = sound("compsognathus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPSOGNATHUS_HURT = sound("compsognathus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPSOGNATHUS_DEATH = sound("compsognathus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLESIOSAURUS_AMBIENT = sound("plesiosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLESIOSAURUS_HURT = sound("plesiosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PLESIOSAURUS_DEATH = sound("plesiosaurus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOSASAURUS_AMBIENT = sound("mosasaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOSASAURUS_HURT = sound("mosasaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> MOSASAURUS_DEATH = sound("mosasaurus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEGOSAURUS_AMBIENT = sound("stegosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEGOSAURUS_WARN = sound("stegosaurus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEGOSAURUS_HURT = sound("stegosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STEGOSAURUS_DEATH = sound("stegosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> ALLOSAURUS_AMBIENT = sound("allosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALLOSAURUS_ROAR = sound("allosaurus.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALLOSAURUS_HURT = sound("allosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ALLOSAURUS_DEATH = sound("allosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYRHINOSAURUS_AMBIENT = sound("pachyrhinosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYRHINOSAURUS_WARN = sound("pachyrhinosaurus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYRHINOSAURUS_HURT = sound("pachyrhinosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYRHINOSAURUS_DEATH = sound("pachyrhinosaurus.death");

    public static final DeferredHolder<SoundEvent, SoundEvent> NANUQSAURUS_AMBIENT = sound("nanuqsaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> NANUQSAURUS_ROAR = sound("nanuqsaurus.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> NANUQSAURUS_HURT = sound("nanuqsaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> NANUQSAURUS_DEATH = sound("nanuqsaurus.death");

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
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_CONIFER = sound("air.conifer");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_SNOW = sound("air.snow");
    public static final DeferredHolder<SoundEvent, SoundEvent> AIR_VOLCANO = sound("air.volcano");

    // the river swamp, the badlands and the canyon
    public static final DeferredHolder<SoundEvent, SoundEvent> SARCOSUCHUS_AMBIENT = sound("sarcosuchus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> SARCOSUCHUS_BITE = sound("sarcosuchus.bite");
    public static final DeferredHolder<SoundEvent, SoundEvent> SARCOSUCHUS_HURT = sound("sarcosuchus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> SARCOSUCHUS_DEATH = sound("sarcosuchus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> BARYONYX_AMBIENT = sound("baryonyx.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> BARYONYX_WARN = sound("baryonyx.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> BARYONYX_HURT = sound("baryonyx.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BARYONYX_DEATH = sound("baryonyx.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROTOCERATOPS_AMBIENT = sound("protoceratops.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROTOCERATOPS_WARN = sound("protoceratops.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROTOCERATOPS_HURT = sound("protoceratops.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PROTOCERATOPS_DEATH = sound("protoceratops.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVIRAPTOR_AMBIENT = sound("oviraptor.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVIRAPTOR_WARN = sound("oviraptor.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVIRAPTOR_HURT = sound("oviraptor.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> OVIRAPTOR_DEATH = sound("oviraptor.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> DILOPHOSAURUS_AMBIENT = sound("dilophosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> DILOPHOSAURUS_WARN = sound("dilophosaurus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> DILOPHOSAURUS_HURT = sound("dilophosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> DILOPHOSAURUS_DEATH = sound("dilophosaurus.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYCEPHALOSAURUS_AMBIENT = sound("pachycephalosaurus.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYCEPHALOSAURUS_WARN = sound("pachycephalosaurus.warn");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYCEPHALOSAURUS_HURT = sound("pachycephalosaurus.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PACHYCEPHALOSAURUS_DEATH = sound("pachycephalosaurus.death");

    private ModSounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(DinosaursMod.id(name)));
    }

    public static void register(IEventBus modBus) {
        SOUNDS.register(modBus);
    }
}
