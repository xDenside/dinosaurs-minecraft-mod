package com.xdenside.dinosaurs.entity.dinosaur;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Therizinosaurus: a feathered plant eater taller than a T. rex, with a pot belly, a long neck and three claws on each
 * hand as long as swords. It is calm and slow and hooks branches down to strip the leaves. Hit it, or hang about too long
 * beside its young, and it rears up and swipes; that hurts and throws you far. Won with plant food, one rider when grown.
 */
public class TherizinosaurusEntity extends MountEntity {
    /** Ticks into a swipe (Action.GORE) when the claws come through. */
    public static final int SWIPE_TICK = 8;
    /** How long a stranger may stand this close to its young before it loses patience, in ticks. */
    public static final int PATIENCE = 80;
    private static final double NEAR_YOUNG = 5;

    private int crowded;

    public TherizinosaurusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.9);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(2.0);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(10);
        xpReward = 14;
    }

    /** How far its claws reach from its middle. */
    public double clawReach() {
        return 4.6 * getScale();
    }

    /** Whether one of its own young is close by: then it minds people standing over it. */
    public boolean withYoung() {
        return !young() && !isTame() && !level().getEntitiesOfClass(TherizinosaurusEntity.class, getBoundingBox().inflate(12, 4, 12),
                other -> other != this && other.getType() == getType() && other.young() && other.isAlive() && !other.isTame()).isEmpty();
    }

    /**
     * Counts how long a stranger has stood close to it or its young; returns that player once patience runs out.
     * Called every tick by its brain.
     */
    public @Nullable Player crowdedBy() {
        if (!withYoung()) {
            crowded = 0;
            return null;
        }
        Player near = level().getNearestPlayer(this, getBbWidth() / 2 + NEAR_YOUNG);
        if (near == null || near.isCreative() || near.isSpectator() || spares(near)) {
            crowded = Math.max(0, crowded - 2);
            return null;
        }
        return ++crowded >= PATIENCE ? near : null;
    }

    public void calmDown() {
        crowded = 0;
    }

    /** The rider's attack key: a swipe of the claws in front of it. */
    @Override
    public void rideAttack() {
        if (action() != Action.GORE && action() != Action.STOMP) {
            startAction(Action.GORE);
        }
    }

    /** Swipe: everything in front of it in reach is hit hard and thrown back. Its rider and its friends are spared. */
    public void swipe(ServerLevel level) {
        boolean hit = false;
        double reach = clawReach();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 1.5, reach), this::swats)) {
            if (near.distanceTo(this) > reach + near.getBbWidth() / 2) {
                continue;
            }
            Vec3 to = near.position().subtract(position());
            float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
            if (angle < 70) {
                doHurtTarget(level, near);
                Vec3 away = to.multiply(1, 0, 1).normalize();
                near.push(away.x * 1.5, 0.55, away.z * 1.5);
                near.syncVelocity = true;
                hit = true;
            }
        }
        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.4F, 0.55F);
        if (hit) {
            playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1.2F, 0.6F);
        }
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (action == Action.GORE) {       // the swipe, ridden or not
            if (tick == SWIPE_TICK && level() instanceof ServerLevel level) {
                swipe(level);
            }
            return;
        }
        if (action == Action.WARN) {        // up tall with the arms spread and a low hiss
            if (!level().isClientSide() && tick == 4) {
                playSound(com.xdenside.dinosaurs.registry.ModSounds.STEGOSAURUS_WARN.get(), isTame() ? 0.8F : 1.3F, getVoicePitch() * 0.8F);
            }
            return;
        }
        super.onActionTick(action, tick);
    }

    /** A leafy branch over its head, within a few blocks, that it could pull down. */
    public @Nullable BlockPos branch() {
        BlockPos at = blockPosition();
        List<BlockPos> found = new java.util.ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-8, 3, -8), at.offset(8, 8, 8))) {
            BlockState state = level().getBlockState(pos);
            if (state.is(net.minecraft.tags.BlockTags.LEAVES) && level().getBlockState(pos.below()).isAir()) {
                found.add(pos.immutable());
                if (found.size() > 24) {
                    break;
                }
            }
        }
        return found.isEmpty() ? null : found.get(random.nextInt(found.size()));
    }

    /** Pulls a branch down to its beak: leaves fall from it and it eats. Never breaks the tree. */
    public void strip(BlockPos leaves) {
        if (level() instanceof ServerLevel level) {
            BlockState state = level.getBlockState(leaves);
            if (state.is(net.minecraft.tags.BlockTags.LEAVES)) {
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(net.minecraft.core.particles.ParticleTypes.BLOCK, state),
                        leaves.getX() + 0.5, leaves.getY() + 0.2, leaves.getZ() + 0.5, 10, 0.4, 0.2, 0.4, 0.05);
                level.playSound(null, leaves, state.getSoundType(level, leaves, this).getBreakSound(), net.minecraft.sounds.SoundSource.NEUTRAL, 0.5F, 0.8F);
            }
        }
    }

    /** Never pushes through trees or houses; it hooks the branches down instead. */
    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected float turnLimit() {
        return action() == Action.GORE || mood() == Mood.HUNT ? 6 : 3;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.5F : 0.72F) + random.nextFloat() * 0.08F;
    }
}
