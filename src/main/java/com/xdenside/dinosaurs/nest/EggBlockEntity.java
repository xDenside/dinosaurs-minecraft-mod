package com.xdenside.dinosaurs.nest;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.config.DinoConfig;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** Counts the seconds an egg has been warm. A cold egg waits; it never dies. */
public class EggBlockEntity extends BlockEntity {
    public static final TagKey<Block> WARMS = TagKey.create(Registries.BLOCK, DinosaursMod.id("warms_eggs"));
    private static final double FAMILY_RANGE = 20;

    private int warmSeconds;
    /** The parents' coats, or -1 for an egg found in the wild. */
    private int mother = -1;
    private int father = -1;

    /** Puts a fresh egg on free ground next to a parent; returns where, or null when there was no room. */
    public static @org.jspecify.annotations.Nullable BlockPos lay(ServerLevel level, BlockPos near, float width, com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies species,
                                                                  com.xdenside.dinosaurs.entity.dinosaur.Coat mother, com.xdenside.dinosaurs.entity.dinosaur.Coat father) {
        int reach = Mth.ceil(width * 0.5F) + 1;
        for (int ring = reach; ring <= reach + 3; ring++) {
            for (int step = 0; step < 16; step++) {
                double angle = (step + level.getRandom().nextFloat()) * Math.PI / 8;
                BlockPos column = near.offset((int) Math.round(Math.cos(angle) * ring), 0, (int) Math.round(Math.sin(angle) * ring));
                for (int dy = 2; dy >= -3; dy--) {
                    BlockPos at = column.above(dy);
                    if (level.getBlockState(at).canBeReplaced() && level.getFluidState(at).isEmpty() && level.getBlockState(at.below()).isFaceSturdy(level, at.below(), net.minecraft.core.Direction.UP)) {
                        level.setBlock(at, com.xdenside.dinosaurs.registry.ModBlocks.EGGS.get(species).get().defaultBlockState(), Block.UPDATE_ALL);
                        if (level.getBlockEntity(at) instanceof EggBlockEntity egg) {
                            egg.mother = mother.ordinal();
                            egg.father = father.ordinal();
                            egg.setChanged();
                        }
                        level.playSound(null, at, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.8F, 0.9F);
                        return at;
                    }
                }
            }
        }
        return null;
    }

    public EggBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.EGG_ENTITY.get(), pos, state);
    }

    /** Something burning or glowing hot within three blocks. */
    public static boolean warm(Level level, BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-3, -2, -3), pos.offset(3, 2, 3)).anyMatch(near -> {
            BlockState state = level.getBlockState(near);
            return state.is(WARMS) && (!state.hasProperty(BlockStateProperties.LIT) || state.getValue(BlockStateProperties.LIT));
        });
    }

    private static int needed() {
        return Math.max(3, (int) (DinoConfig.HATCH_MINUTES.get() * 60));
    }

    public int minutesLeft() {
        return Math.max(1, Mth.ceil((needed() - warmSeconds) / 60F));
    }

    /** For tests. */
    public void warmFor(int seconds) {
        warmSeconds += seconds;
    }

    static void tick(Level level, BlockPos pos, BlockState state, EggBlockEntity egg) {
        if ((level.getGameTime() + pos.hashCode()) % 20 != 0 || !warm(level, pos)) {
            return;
        }
        ServerLevel server = (ServerLevel) level;
        egg.warmSeconds++;
        egg.setChanged();
        int needed = needed();
        int cracks = egg.warmSeconds > needed * 0.85 ? 2 : egg.warmSeconds > needed * 0.5 ? 1 : 0;
        if (egg.warmSeconds >= needed) {
            hatch(server, pos, state);
        } else if (cracks > state.getValue(EggBlock.HATCH)) {
            level.setBlock(pos, state.setValue(EggBlock.HATCH, cracks), Block.UPDATE_CLIENTS);
            level.playSound(null, pos, SoundEvents.SNIFFER_EGG_CRACK, SoundSource.BLOCKS, 0.8F, 0.8F);
            shell(server, pos, state, 8);
        } else if (cracks == 2 && level.getRandom().nextInt(4) == 0) {      // someone is knocking
            level.playSound(null, pos, SoundEvents.TURTLE_EGG_CRACK, SoundSource.BLOCKS, 0.4F, 0.7F + level.getRandom().nextFloat() * 0.2F);
            shell(server, pos, state, 3);
        }
    }

    private static void shell(ServerLevel level, BlockPos pos, BlockState state, int count) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, count, 0.18, 0.2, 0.18, 0);
    }

    private static void hatch(ServerLevel level, BlockPos pos, BlockState state) {
        com.xdenside.dinosaurs.entity.dinosaur.Coat coat = level.getBlockEntity(pos) instanceof EggBlockEntity found
                ? com.xdenside.dinosaurs.entity.dinosaur.Coat.hatch(found.mother, found.father, level.getRandom()) : com.xdenside.dinosaurs.entity.dinosaur.Coat.wild(level.getRandom());
        shell(level, pos, state, 40);
        level.removeBlock(pos, false);
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_HATCH, SoundSource.BLOCKS, 0.9F, 0.8F);
        if (state.getBlock() instanceof EggBlock egg && ModEntities.DINOSAURS.get(egg.species()).get().create(level, EntitySpawnReason.BREEDING) instanceof CompanionEntity baby) {
            Player family = level.getNearestPlayer(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, FAMILY_RANGE, p -> !p.isSpectator());
            float yaw = family == null ? level.getRandom().nextFloat() * 360
                    : (float) Math.toDegrees(Math.atan2(pos.getX() + 0.5 - family.getX(), family.getZ() - pos.getZ() - 0.5));
            baby.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw, 0);
            baby.yBodyRot = baby.yHeadRot = yaw;
            baby.bond().hatch(family);
            baby.setCoat(coat);
            level.addFreshEntity(baby);
            baby.playAmbientSound();
            if (family != null) {
                baby.bond().tell(family, "hatched", net.minecraft.ChatFormatting.GREEN);
                if (coat.rare) {
                    family.sendSystemMessage(net.minecraft.network.chat.Component.translatable("bond.dinosaurs.rare_coat", baby.getDisplayName(),
                            net.minecraft.network.chat.Component.translatable(coat.key())).withStyle(net.minecraft.ChatFormatting.GOLD));
                }
            }
        }
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        output.putInt("Mother", mother);
        output.putInt("Father", father);
        output.putInt("WarmSeconds", warmSeconds);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        mother = input.getIntOr("Mother", -1);
        father = input.getIntOr("Father", -1);
        warmSeconds = input.getIntOr("WarmSeconds", 0);
    }
}
