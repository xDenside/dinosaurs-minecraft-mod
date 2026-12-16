package com.xdenside.dinosaurs.alive;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * A wild animal feeding at a carcass, each kind in its turn: the hunters while it is fresh, then the compies once the hunters have
 * gone, and Pteranodons that have landed beside it. Each takes a place of its own round it and tears at it now and then.
 * Hurt, or with a player close by, it stops and the usual goals take over.
 */
public final class FeedGoal extends Goal {
    public enum Kind {
        HUNTER(26, 700), COMPY(30, 600), FLYER(10, 500);

        final double smells;
        final int meal;

        Kind(double smells, int meal) {
            this.smells = smells;
            this.meal = meal;
        }
    }

    private final CompanionEntity dino;
    private final Kind kind;
    private @Nullable BlockPos carcass;
    private int nextLook;
    private int eating;
    private int ticks;
    private int fedUntil;

    public FeedGoal(CompanionEntity dino, Kind kind) {
        this.dino = dino;
        this.kind = kind;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    /** Which carcasses this one would go to: hunters only a fresh one of their own kill's age, the rest once the hunters are done. */
    private boolean wants(long age, int stage) {
        return switch (kind) {
            case HUNTER -> stage == CarcassBlock.FRESH && age < Carcasses.HUNTERS_DONE;
            case COMPY -> stage != CarcassBlock.BONES && age >= Carcasses.HUNTERS_DONE - 200;
            case FLYER -> stage != CarcassBlock.BONES;
        };
    }

    @Override
    public boolean canUse() {
        if (Carcasses.count() == 0 || dino.tickCount < nextLook || dino.tickCount < fedUntil || !(dino.level() instanceof ServerLevel level)) {
            return false;
        }
        nextLook = dino.tickCount + 20 + dino.getRandom().nextInt(10);
        if (dino.isTame() || dino.isVehicle() || dino.isPassenger() || dino.isLeashed() || dino.getTarget() != null && dino.getTarget().isAlive() || hurtLately()
                || kind == Kind.FLYER && (!dino.grounded() || !((FlyerEntity) dino).perching())
                || dino instanceof ApexPredatorEntity apex && (apex.retreating() || apex.mood() == Mood.CHARGE)) {
            return false;
        }
        carcass = Carcasses.nearest(level, dino.position(), kind.smells, this::wants).orElse(null);
        if (carcass == null) {
            return false;
        }
        // the small ones keep away while a hunter is still at it
        return kind == Kind.HUNTER || level.getEntitiesOfClass(CompanionEntity.class, new AABB(carcass).inflate(9, 4, 9),
                other -> !other.isTame() && other.isAlive() && (other instanceof ApexPredatorEntity || other instanceof PackHunterEntity)).isEmpty();
    }

    private boolean hurtLately() {
        return dino.getLastHurtByMob() != null && dino.tickCount - dino.getLastHurtByMobTimestamp() < 100;
    }

    @Override
    public boolean canContinueToUse() {
        if (carcass == null || !dino.level().getBlockState(carcass).is(Alive.CARCASS.get()) || hurtLately() || ticks > kind.meal + 400 || dino.isVehicle()) {
            return false;
        }
        if (eating > kind.meal) {
            return false;
        }
        // somebody walking right up to it: the hunters turn on them, the small ones scatter
        Player close = dino.level().getNearestPlayer(dino, kind == Kind.HUNTER ? 5 : 3.5);
        return close == null || close.isSpectator() || close.isCreative() || close.isCrouching() && kind != Kind.HUNTER;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        eating = 0;
        dino.setMood(Mood.CALM);
    }

    @Override
    public void stop() {
        dino.getNavigation().stop();
        if (eating > kind.meal / 2) {
            fedUntil = dino.tickCount + 6000;      // full: it leaves the rest
            if (dino instanceof ApexPredatorEntity apex) {
                apex.ate();
            }
        } else {
            fedUntil = dino.tickCount + 200;
        }
        carcass = null;
    }

    /** Its own place round the carcass, near enough for its jaws. */
    private Vec3 place() {
        double reach = switch (kind) {
            case HUNTER -> dino.mouth() * dino.getScale() + 0.4;
            case COMPY -> 0.9;
            case FLYER -> 1.4;
        };
        double angle = dino.getId() * 2.39996;      // the golden angle: neighbours never share a place
        return Vec3.atBottomCenterOf(carcass).add(Math.cos(angle) * reach, 0, Math.sin(angle) * reach);
    }

    @Override
    public void tick() {
        if (carcass == null || !dino.level().getBlockState(carcass).is(Alive.CARCASS.get())) {
            return;      // cut up or gone since the last check
        }
        ticks++;
        Vec3 middle = Vec3.atBottomCenterOf(carcass);
        Vec3 spot = place();
        double off = dino.position().subtract(spot).horizontalDistance();
        if (eating == 0 && off > 1.2) {
            if (ticks % 10 == 1) {
                dino.getNavigation().moveTo(spot.x, spot.y, spot.z, kind == Kind.HUNTER ? 1.1 : 1.0);
            }
            dino.getLookControl().setLookAt(middle.x, middle.y + 0.3, middle.z, 10, 30);
            if (ticks < 300 || dino.position().distanceTo(middle) > 4 + dino.getBbWidth()) {
                return;
            }
        }
        if (eating == 0) {
            dino.getNavigation().stop();
        }
        eating++;
        Vec3 to = middle.subtract(dino.position());
        dino.setYRot(Mth.approachDegrees(dino.getYRot(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 6));
        dino.yBodyRot = dino.getYRot();
        dino.getLookControl().setLookAt(middle.x, middle.y + 0.2, middle.z, 10, 40);
        int every = kind == Kind.HUNTER ? 34 : 50;
        if (eating % every == every / 2 && dino.action() == Action.NONE) {
            tear((ServerLevel) dino.level(), middle);
        }
    }

    /** One bite: the move, a spray of red bits, a wet sound. */
    private void tear(ServerLevel level, Vec3 middle) {
        switch (kind) {
            case HUNTER -> dino.startAction(Action.BITE);
            case COMPY -> dino.startAction(Action.GRAZE);
            case FLYER -> {}
        }
        int stage = level.getBlockState(carcass).getValue(CarcassBlock.STAGE);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, stage == CarcassBlock.BONES ? Blocks.BONE_BLOCK.defaultBlockState() : Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()),
                middle.x, middle.y + 0.35, middle.z, kind == Kind.HUNTER ? 8 : 3, 0.25, 0.1, 0.25, 0.05);
        if (kind == Kind.HUNTER) {
            boolean big = dino instanceof ApexPredatorEntity;
            dino.playSound(big ? ModSounds.TYRANNOSAURUS_BITE.get() : ModSounds.VELOCIRAPTOR_BITE.get(), big ? 0.7F : 0.5F, dino.getVoicePitch() * 0.9F);
        } else {
            dino.playSound(SoundEvents.HONEY_BLOCK_STEP, 0.35F, 0.7F + dino.getRandom().nextFloat() * 0.2F);
        }
    }
}
