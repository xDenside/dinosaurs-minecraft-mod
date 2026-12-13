package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Light, fast hunters that work together: one or two attack while the others circle round the back. A wild one never
 * trusts anybody; one that hatched beside a player hunts with them and brings back what the prey dropped.
 */
public class PackHunterEntity extends CompanionEntity {
    private static final double PACK_RANGE = 36;

    private List<PackHunterEntity> pack = List.of(this);
    private int packCheck;
    private @Nullable Vec3 kill;
    private int killUntil;

    public PackHunterEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(adultStep());
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.2);
        xpReward = 8;
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
    }

    @Override
    public boolean canBeWon() {
        return false;
    }

    @Override
    public double mouth() {
        return 1.5;
    }

    @Override
    protected float adultStep() {
        return 1.1F;
    }

    /** Where it made its last kill, for a minute. */
    public @Nullable Vec3 kill() {
        return tickCount < killUntil ? kill : null;
    }

    @Override
    public boolean killedEntity(ServerLevel level, LivingEntity victim, DamageSource source) {
        kill = victim.position();
        killUntil = tickCount + 1200;
        return super.killedEntity(level, victim, source);
    }

    /** The pack in a fixed order; the first one leads. */
    public List<PackHunterEntity> pack() {
        if (tickCount >= packCheck || pack.stream().anyMatch(other -> !other.isAlive())) {
            packCheck = tickCount + 30;
            pack = level().getEntitiesOfClass(PackHunterEntity.class, getBoundingBox().inflate(PACK_RANGE, 14, PACK_RANGE),
                    other -> other.getType() == getType() && other.isAlive() && other.isTame() == isTame() && !other.young());
            pack.sort(Comparator.comparingInt(Entity::getId));
            if (pack.isEmpty()) {
                pack = List.of(this);
            }
        }
        return pack;
    }

    public PackHunterEntity leader() {
        return pack().getFirst();
    }

    public int rank() {
        return Math.max(0, pack().indexOf(this));
    }

    /** One raptor's prey is everyone's prey. */
    @Override
    public void setTarget(@Nullable LivingEntity target) {
        super.setTarget(target);
        if (getTarget() != null && !level().isClientSide()) {
            for (PackHunterEntity other : pack()) {
                if (other != this && other.getTarget() == null && other.distanceTo(target) < 40) {
                    other.joinHunt(target);
                }
            }
        }
    }

    private void joinHunt(LivingEntity target) {
        super.setTarget(target);
    }

    @Override
    protected void onActionTick(Action action, int tick) {
        if (level().isClientSide()) {
            return;
        }
        if (action == Action.CALL && (tick == 6 || tick == 17)) {
            playSound(ModSounds.VELOCIRAPTOR_CALL.get(), 2.2F, getVoicePitch());
        }
        if (action == Action.BITE && tick == 7) {
            playSound(ModSounds.VELOCIRAPTOR_BITE.get(), 1.0F, getVoicePitch());
            LivingEntity target = getTarget();
            if (target != null && distanceTo(target) - target.getBbWidth() / 2 < 2.6) {
                doHurtTarget((ServerLevel) level(), target);
            }
        }
    }

    @Override
    protected boolean smashes() {
        return false;
    }

    @Override
    protected float turnLimit() {
        return 24;
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return true;
    }

    public static float footDown(float run) {
        return Mth.lerp(run, 0.58F, 0.34F);
    }

    @Override
    protected float strideBlocks(float run) {
        return 20F / 16 / footDown(run);
    }

    @Override
    protected int feet() {
        return 2;
    }

    @Override
    protected float footWeight(float run) {
        return 0;
    }

    @Override
    protected void footfall(float weight) {
        BlockPos below = getOnPos();
        BlockState ground = level().getBlockState(below);
        if (!ground.isAir()) {
            var sound = ground.getSoundType(level(), below, this);
            stepper.step(this, sound.getStepSound(), sound.getVolume() * (0.12F - 0.09F * stalk), sound.getPitch());
        }
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return mood() == Mood.STALK || action() != Action.NONE ? null : ModSounds.VELOCIRAPTOR_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ModSounds.VELOCIRAPTOR_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ModSounds.VELOCIRAPTOR_DEATH.get();
    }

    @Override
    public int getAmbientSoundInterval() {
        return mood() == Mood.HUNT ? 100 : isTame() ? 900 : 340;
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.7F : 0.92F) + random.nextFloat() * 0.16F;
    }
}
