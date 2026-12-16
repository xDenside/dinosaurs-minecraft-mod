package com.xdenside.dinosaurs.registry;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.home.NestBedBlock;
import com.xdenside.dinosaurs.home.TroughBlock;
import com.xdenside.dinosaurs.home.TroughBlockEntity;
import com.xdenside.dinosaurs.nest.EggBlock;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.journal.LoosePageBlock;
import com.xdenside.dinosaurs.world.SprayBlock;
import com.xdenside.dinosaurs.world.TarBlock;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.ColorRGBA;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Prehistoric blocks. Group them by region in separate files once the list grows. */
public final class ModBlocks {
    static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(DinosaursMod.MOD_ID);

    // Cretaceous Delta
    public static final DeferredBlock<ColoredFallingBlock> VOLCANIC_ASH = BLOCKS.registerBlock("volcanic_ash",
            p -> new ColoredFallingBlock(new ColorRGBA(0xFF4A4546), p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<UntintedParticleLeavesBlock> MAGNOLIA_LEAVES = BLOCKS.registerBlock("magnolia_leaves",
            p -> new UntintedParticleLeavesBlock(0.02F, ParticleTypes.CHERRY_LEAVES,
                    net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer.noAmbientSound(), p),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.CHERRY_LEAVES).sound(SoundType.GRASS));
    public static final DeferredBlock<DoublePlantBlock> HORSETAIL = BLOCKS.registerBlock("horsetail",
            DoublePlantBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.LARGE_FERN));
    public static final DeferredBlock<BushBlock> CYCAD = BLOCKS.registerBlock("cycad",
            BushBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FERN));

    private static final java.util.function.Supplier<BlockBehaviour.Properties> ROCK =
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_WHITE);
    public static final DeferredBlock<Block> DELTA_LIMESTONE = BLOCKS.registerSimpleBlock("delta_limestone", ROCK);
    public static final DeferredBlock<Block> BANDED_LIMESTONE = BLOCKS.registerSimpleBlock("banded_limestone", ROCK);
    public static final DeferredBlock<Block> MOSSY_LIMESTONE = BLOCKS.registerSimpleBlock("mossy_limestone", ROCK);
    /** Lies under waterfalls and throws up their mist. */
    /** The pale crust of a hot spring. It glows a little, which also keeps the water from freezing. */
    public static final DeferredBlock<SprayBlock> SINTER = BLOCKS.registerBlock("sinter", SprayBlock::new, () -> BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_WHITE)
            .strength(1, 3).requiresCorrectToolForDrops().sound(SoundType.CALCITE).lightLevel(state -> 13));
    public static final DeferredBlock<SprayBlock> WET_LIMESTONE = BLOCKS.registerBlock("wet_limestone", SprayBlock::new, ROCK);
    public static final DeferredBlock<Block> FOREST_FLOOR = BLOCKS.registerSimpleBlock("forest_floor",
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.PODZOL).sound(SoundType.ROOTED_DIRT));
    public static final DeferredBlock<RotatedPillarBlock> REDWOOD_LOG = log("redwood_log", MapColor.COLOR_BROWN);
    public static final DeferredBlock<RotatedPillarBlock> REDWOOD_WOOD = log("redwood_wood", MapColor.COLOR_BROWN);
    public static final DeferredBlock<RotatedPillarBlock> ARAUCARIA_LOG = log("araucaria_log", MapColor.COLOR_GRAY);
    public static final DeferredBlock<RotatedPillarBlock> ARAUCARIA_WOOD = log("araucaria_wood", MapColor.COLOR_GRAY);
    public static final DeferredBlock<UntintedParticleLeavesBlock> REDWOOD_LEAVES = needles("redwood_leaves");
    public static final DeferredBlock<UntintedParticleLeavesBlock> ARAUCARIA_LEAVES = needles("araucaria_leaves");
    public static final DeferredBlock<UntintedParticleLeavesBlock> FIR_LEAVES = needles("fir_leaves");
    public static final DeferredBlock<UntintedParticleLeavesBlock> GINKGO_LEAVES = needles("ginkgo_leaves");
    public static final DeferredBlock<BushBlock> GIANT_FERN = BLOCKS.registerBlock("giant_fern",
            BushBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FERN));
    public static final DeferredBlock<BushBlock> GIANT_LEAF = BLOCKS.registerBlock("giant_leaf",
            BushBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.FERN));

    // Places
    public static final DeferredBlock<TarBlock> TAR = BLOCKS.registerBlock("tar", TarBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.8F).sound(SoundType.HONEY_BLOCK).noOcclusion()
                    .isViewBlocking((state, level, pos, box) -> false).isSuffocating((state, level, pos) -> false));
    public static final DeferredBlock<RotatedPillarBlock> ANCIENT_BONE = BLOCKS.registerBlock("ancient_bone", RotatedPillarBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BONE_BLOCK));
    public static final DeferredBlock<LoosePageBlock> LOOSE_PAGE = BLOCKS.registerBlock("loose_page", LoosePageBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).instabreak().sound(SoundType.GRASS).noOcclusion().noCollision()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));

    // Home
    public static final DeferredBlock<TroughBlock> TROUGH = BLOCKS.registerBlock("trough", TroughBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(1.5F).sound(SoundType.WOOD).noOcclusion().ignitedByLava());
    public static final DeferredBlock<NestBedBlock> NEST_BED = BLOCKS.registerBlock("nest_bed", NestBedBlock::new,
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.4F).sound(SoundType.ROOTED_DIRT).noOcclusion()
                    .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED));

    private static final Map<DinosaurSpecies, DeferredBlock<NestBlock>> ALL_NESTS = new LinkedHashMap<>();
    private static final Map<DinosaurSpecies, DeferredBlock<EggBlock>> ALL_EGGS = new LinkedHashMap<>();
    /** The kinds that nest, and so can be raised. */
    public static final Map<DinosaurSpecies, DeferredBlock<NestBlock>> NESTS = Collections.unmodifiableMap(ALL_NESTS);
    public static final Map<DinosaurSpecies, DeferredBlock<EggBlock>> EGGS = Collections.unmodifiableMap(ALL_EGGS);

    static {
        for (DinosaurSpecies species : List.of(Species.TRICERATOPS, Species.PARASAUROLOPHUS, Species.ANKYLOSAURUS, Species.VELOCIRAPTOR,
                Species.BRACHIOSAURUS, Species.PTERANODON, Species.TYRANNOSAURUS, Species.GALLIMIMUS,
                Species.STEGOSAURUS, Species.ALLOSAURUS, Species.PACHYRHINOSAURUS, Species.NANUQSAURUS, Species.DIPLODOCUS, Species.COMPSOGNATHUS,
                Species.BARYONYX, Species.PROTOCERATOPS, Species.OVIRAPTOR, Species.DILOPHOSAURUS, Species.PACHYCEPHALOSAURUS,
                Species.SPINOSAURUS, Species.QUETZALCOATLUS, Species.THERIZINOSAURUS, Species.TROODON,
                Species.IGUANODON, Species.MICRORAPTOR, Species.DEINONYCHUS, Species.KENTROSAURUS)) {
            ALL_NESTS.put(species, BLOCKS.registerBlock(species.id() + "_nest", props -> new NestBlock(species, props),
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.DIRT).strength(0.8F).sound(SoundType.ROOTED_DIRT).noOcclusion()));
            ALL_EGGS.put(species, BLOCKS.registerBlock(species.id() + "_egg", props -> new EggBlock(species, props),
                    () -> BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(0.5F).sound(SoundType.METAL).noOcclusion()
                            .pushReaction(net.minecraft.world.level.material.PushReaction.POPPED)));
        }
    }

    public static final DeferredBlock<NestBlock> TRICERATOPS_NEST = NESTS.get(Species.TRICERATOPS);
    public static final DeferredBlock<EggBlock> TRICERATOPS_EGG = EGGS.get(Species.TRICERATOPS);

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DinosaursMod.MOD_ID);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<EggBlockEntity>> EGG_ENTITY = BLOCK_ENTITIES.register("egg",
            () -> new BlockEntityType<>(EggBlockEntity::new, EGGS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TroughBlockEntity>> TROUGH_ENTITY = BLOCK_ENTITIES.register("trough",
            () -> new BlockEntityType<>(TroughBlockEntity::new, TROUGH.get()));

    // The far lands: black sand and smoking vents in the badlands, fossils in the rock, skulls to put on show
    public static final DeferredBlock<ColoredFallingBlock> BLACK_SAND = BLOCKS.registerBlock("black_sand",
            p -> new ColoredFallingBlock(new ColorRGBA(0xFF2B2A2D), p),
            () -> BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(0.5F).sound(SoundType.SAND));
    public static final DeferredBlock<com.xdenside.dinosaurs.world.VentBlock> VENT = BLOCKS.registerBlock("vent", com.xdenside.dinosaurs.world.VentBlock::new,
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BASALT).lightLevel(state -> 5).requiresCorrectToolForDrops());
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.xdenside.dinosaurs.world.VentBlock.Vent>> VENT_ENTITY = BLOCK_ENTITIES.register("vent",
            () -> new BlockEntityType<>(com.xdenside.dinosaurs.world.VentBlock.Vent::new, VENT.get()));
    public static final DeferredBlock<com.xdenside.dinosaurs.fossil.FossilBlock> FOSSIL_STONE = fossil("fossil_stone", () -> Blocks.COBBLESTONE, 0.04F, Blocks.STONE);
    public static final DeferredBlock<com.xdenside.dinosaurs.fossil.FossilBlock> FOSSIL_TUFF = fossil("fossil_tuff", () -> Blocks.TUFF, 0.05F, Blocks.TUFF);
    public static final DeferredBlock<com.xdenside.dinosaurs.fossil.FossilBlock> FOSSIL_TERRACOTTA = fossil("fossil_terracotta", () -> Blocks.TERRACOTTA, 0.04F, Blocks.TERRACOTTA);
    private static final Map<String, DeferredBlock<com.xdenside.dinosaurs.fossil.FossilSkullBlock>> ALL_SKULLS = new LinkedHashMap<>();
    /** Fossil skulls by species id, in the order of the journal. */
    public static final Map<String, DeferredBlock<com.xdenside.dinosaurs.fossil.FossilSkullBlock>> SKULLS = Collections.unmodifiableMap(ALL_SKULLS);

    static {
        for (String kind : com.xdenside.dinosaurs.journal.JournalNotes.SKULLS) {
            ALL_SKULLS.put(kind, BLOCKS.registerBlock(kind + "_skull", props -> new com.xdenside.dinosaurs.fossil.FossilSkullBlock(kind, props),
                    () -> BlockBehaviour.Properties.ofFullCopy(Blocks.BONE_BLOCK).strength(1.2F).noOcclusion()));
        }
    }

    private static DeferredBlock<com.xdenside.dinosaurs.fossil.FossilBlock> fossil(String name, java.util.function.Supplier<Block> plain, float skulls, Block like) {
        return BLOCKS.registerBlock(name, props -> new com.xdenside.dinosaurs.fossil.FossilBlock(plain, skulls, props),
                () -> BlockBehaviour.Properties.ofFullCopy(like).strength(2.5F, 6).requiresCorrectToolForDrops());
    }

    private static DeferredBlock<RotatedPillarBlock> log(String name, MapColor color) {
        return BLOCKS.registerBlock(name, RotatedPillarBlock::new, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.DARK_OAK_LOG).mapColor(color));
    }

    private static DeferredBlock<UntintedParticleLeavesBlock> needles(String name) {
        return BLOCKS.registerBlock(name, p -> new UntintedParticleLeavesBlock(0.004F, ParticleTypes.PALE_OAK_LEAVES,
                        net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer.noAmbientSound(), p),
                () -> BlockBehaviour.Properties.ofFullCopy(Blocks.SPRUCE_LEAVES));
    }

    private ModBlocks() {}

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
    }
}
