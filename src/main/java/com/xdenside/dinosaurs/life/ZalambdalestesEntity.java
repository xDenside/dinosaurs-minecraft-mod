package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.VegetationBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

/**
 * Zalambdalestes, one of the small furry things that lived under the dinosaurs' feet: shrew-sized, long-snouted, out at dusk
 * and at night. It scurries in short dashes, sits still under ferns, and runs from people and from the small hunters
 * (it is on the menu of a Compsognathus: entity tag {@code dinosaurs:small_prey}).
 */
public class ZalambdalestesEntity extends PathfinderMob {
    public ZalambdalestesEntity(EntityType<? extends ZalambdalestesEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3).add(Attributes.MOVEMENT_SPEED, 0.3);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.8));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Player.class, 7, 1.5, 1.9));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, DinosaurEntity.class, 8, 1.5, 1.9, dino -> dino.getBbWidth() < 1.5F || dino instanceof Mob hunter && hunter.getTarget() == this));
        goalSelector.addGoal(3, new Hide(this));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 1.2, 0.02F) {
            {
                setInterval(30);
            }
        });
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    /** Any small plant: ferns, cycads, grass, flowers. */
    static boolean cover(BlockState state) {
        return state.getBlock() instanceof VegetationBlock && state.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    public boolean hidden() {
        return cover(level().getBlockState(blockPosition()));
    }

    /** By day, or with someone about, it goes to the nearest fern and sits under it for a while. */
    static final class Hide extends Goal {
        private final ZalambdalestesEntity critter;
        private @Nullable BlockPos fern;
        private int sit;

        Hide(ZalambdalestesEntity critter) {
            this.critter = critter;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean wary() {
            return critter.level().isBrightOutside() || critter.level().getNearestPlayer(critter, 14) != null;
        }

        @Override
        public boolean canUse() {
            if (critter.getRandom().nextInt(critter.hidden() ? 4 : 20) != 0 || !wary()) {
                return false;
            }
            fern = null;
            BlockPos at = critter.blockPosition();
            for (BlockPos pos : BlockPos.withinManhattan(at, 6)) {
                if (cover(critter.level().getBlockState(pos)) && !critter.level().getBlockState(pos.below()).getCollisionShape(critter.level(), pos.below()).isEmpty()) {
                    fern = pos.immutable();
                    break;
                }
            }
            return fern != null;
        }

        @Override
        public void start() {
            sit = 100 + critter.getRandom().nextInt(200);
            critter.getNavigation().moveTo(fern.getX() + 0.5, fern.getY(), fern.getZ() + 0.5, 1.4);
        }

        @Override
        public boolean canContinueToUse() {
            return sit > 0 && fern != null && cover(critter.level().getBlockState(fern));
        }

        @Override
        public void tick() {
            if (critter.blockPosition().equals(fern) || critter.getNavigation().isDone()) {
                critter.getNavigation().stop();
                sit--;
            }
        }

        @Override
        public void stop() {
            fern = null;
        }
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        return true;
    }

    @Override
    protected float getSoundVolume() {
        return 0.2F;
    }

    @Override
    public float getVoicePitch() {
        return 1.9F + random.nextFloat() * 0.2F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return random.nextInt(3) == 0 ? SoundEvents.SILVERFISH_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
    }
}
