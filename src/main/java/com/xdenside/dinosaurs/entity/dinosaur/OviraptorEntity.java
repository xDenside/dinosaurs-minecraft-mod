package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * The Oviraptor: a feathered egg thief of the badlands. It sneaks up to other animals' nests, takes an egg in its beak and
 * runs. Hit it and it drops the egg. A tame one never touches your nests, but brings you the eggs of wild ones.
 */
public class OviraptorEntity extends CompsognathusEntity {
    /** How far the parents of a nest notice a thief. */
    private static final double PARENTS = 20;

    private int nextRaid;

    public OviraptorEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(6);
        xpReward = 4;
        nextRaid = 200 + random.nextInt(600);
    }

    @Override
    public boolean canBeWon() {
        return false;
    }

    /** Ready to go looking for a nest. */
    public boolean wantsEggs() {
        return tickCount >= nextRaid && carried().isEmpty() && !young() && alarm() == null;
    }

    public void rested() {
        nextRaid = tickCount + (isTame() ? 600 : 1200) + random.nextInt(1200);
    }

    /** A nest it may take from: someone else's with eggs in it; a tame one only goes for wild nests, with wild parents about. */
    public boolean mayRaid(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof NestBlock nest) || state.getValue(NestBlock.EGGS) == 0 || nest.species() == species()) {
            return false;
        }
        return !isTame() || !parents(pos, nest.species()).isEmpty();
    }

    private java.util.List<CompanionEntity> parents(BlockPos pos, DinosaurSpecies kind) {
        return level().getEntitiesOfClass(CompanionEntity.class, new AABB(pos).inflate(PARENTS + 6, 10, PARENTS + 6),
                dino -> dino.species() == kind && dino.isAlive() && !dino.isTame() && !dino.young());
    }

    /** Takes one egg from the nest and holds it in its beak. The parents who see it come after it. */
    public void takeEgg(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (!(state.getBlock() instanceof NestBlock nest) || !mayRaid(pos) || !(level() instanceof ServerLevel level)) {
            return;
        }
        level.setBlockAndUpdate(pos, state.setValue(NestBlock.EGGS, state.getValue(NestBlock.EGGS) - 1));
        hold(new ItemStack(ModBlocks.EGGS.get(nest.species()).get()), 600 + random.nextInt(600));
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.6F, 1.1F);
        rested();
        for (CompanionEntity parent : parents(pos, nest.species())) {
            if (parent.distanceTo(this) < 9 || parent.hasLineOfSight(this)) {
                if (parent instanceof HerdGrazerEntity herd) {
                    herd.raiseAlarm(this);
                } else {
                    parent.setTarget(this);
                }
            }
        }
    }

    /** Whatever hits it makes it drop the egg. */
    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt && !carried().isEmpty()) {
            dropCarried();
        }
        return hurt;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.4F : 0.9F) + random.nextFloat() * 0.12F;
    }
}
