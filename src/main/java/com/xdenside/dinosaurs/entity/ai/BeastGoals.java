package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.BaryonyxEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DilophosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import com.xdenside.dinosaurs.entity.dinosaur.OviraptorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PachycephalosaurusEntity;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import com.xdenside.dinosaurs.entity.dinosaur.ProtoceratopsEntity;
import com.xdenside.dinosaurs.entity.dinosaur.SarcosuchusEntity;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.fish.AbstractFish;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** The brains of the river swamp, badlands and canyon animals. Each has a class of its own, so it gets goals of its own. */
final class BeastGoals {
    private BeastGoals() {}

    /** Adds the goals for one of them; false for every other kind. */
    static boolean add(DinosaurEntity dino) {
        switch (dino) {
            case com.xdenside.dinosaurs.entity.dinosaur.IguanodonEntity thumb -> MoreKindGoals.iguanodon(thumb);
            case com.xdenside.dinosaurs.entity.dinosaur.MicroraptorEntity glider -> MoreKindGoals.microraptor(glider);
            case com.xdenside.dinosaurs.entity.dinosaur.DeinonychusEntity claw -> MoreKindGoals.deinonychus(claw);
            case com.xdenside.dinosaurs.entity.dinosaur.KentrosaurusEntity spikes -> MoreKindGoals.kentrosaurus(spikes);
            case SarcosuchusEntity croc -> sarcosuchus(croc);
            case BaryonyxEntity fisher -> baryonyx(fisher);
            case DilophosaurusEntity spitter -> dilophosaurus(spitter);
            case OviraptorEntity thief -> {
                BehaviorGoals.addHerdGoals(thief);
                thief.goalSelector.addGoal(2, new Raid(thief));
                thief.goalSelector.addGoal(2, new CompyGoals.Getaway(thief));
                thief.goalSelector.addGoal(2, new CompyGoals.Bring(thief));
            }
            case PachycephalosaurusEntity butter -> {
                BehaviorGoals.addHerdGoals(butter);
                butter.goalSelector.addGoal(3, new Spar(butter));
            }
            case ProtoceratopsEntity grazer -> BehaviorGoals.addHerdGoals(grazer);
            case com.xdenside.dinosaurs.entity.dinosaur.TherizinosaurusEntity giant -> NewKindGoals.therizinosaurus(giant);
            case com.xdenside.dinosaurs.entity.dinosaur.TroodonEntity sneak -> NewKindGoals.troodon(sneak);
            case com.xdenside.dinosaurs.entity.dinosaur.CarnotaurusEntity bull -> NewKindGoals.carnotaurus(bull);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static boolean wanders(CompanionEntity dino) {
        return !dino.isTame() || dino.order() == Bond.Order.WANDER;
    }

    // --- Sarcosuchus --------------------------------------------------------------------------------------------------

    private static void sarcosuchus(SarcosuchusEntity dino) {
        dino.goalSelector.addGoal(1, new Ambush(dino));
        dino.goalSelector.addGoal(4, new Bask(dino));
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 10.0F, 0.02F));
        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino));
        dino.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(dino, LivingEntity.class, 10, true, false,
                (prey, level) -> !dino.full() && dino.prey(prey) && dino.distanceTo(prey) < 7 && (dino.isInWater() || dino.atBank())
                        && SarcosuchusEntity.nearWater(prey.blockPosition(), level, 3)));
    }

    /** A lunge from the water's edge, the bite, the roll; on land it soon gives up. */
    static final class Ambush extends Goal {
        private final SarcosuchusEntity dino;
        private int rest;
        private int chased;

        Ambush(SarcosuchusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            return dino.getTarget() != null || dino.action() == Action.ROLL;
        }

        @Override
        public boolean canContinueToUse() {
            LivingEntity target = dino.getTarget();
            if (dino.action() == Action.ROLL || dino.action() == Action.BITE) {
                return true;
            }
            return target != null && target.isAlive() && chased < 160 && dino.distanceTo(target) < 14;
        }

        @Override
        public void start() {
            chased = 0;
            rest = 6;
            dino.setMood(Mood.HUNT);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            dino.getNavigation().stop();
            if (dino.action() != Action.ROLL) {
                dino.setTarget(null);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            rest--;
            if (dino.action() == Action.ROLL) {
                dino.getNavigation().stop();
                return;
            }
            LivingEntity target = dino.getTarget();
            if (target == null) {
                return;
            }
            dino.getLookControl().setLookAt(target, 20, 20);
            double distance = dino.distanceTo(target);
            if (!dino.isInWater()) {
                chased += 2;        // slow and unhappy on land
            }
            chased++;
            if (distance < 5.5 && rest <= 0 && dino.action() == Action.NONE && facing(target, 50)) {
                // The lunge: a sudden surge out of the shallows.
                Vec3 to = target.position().subtract(dino.position()).multiply(1, 0, 1).normalize();
                dino.setDeltaMovement(to.x * 0.75, 0.18, to.z * 0.75);
                dino.startAction(Action.BITE);
                rest = 40;
                return;
            }
            if (dino.action() == Action.NONE && dino.tickCount % 6 == 0) {
                dino.getNavigation().moveTo(target, dino.isInWater() ? 1.6 : 1.0);
            }
        }

        private boolean facing(LivingEntity target, float degrees) {
            Vec3 to = target.position().subtract(dino.position());
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            return Math.abs(Mth.wrapDegrees(yaw - dino.yBodyRot)) < degrees;
        }
    }

    /** Goes to the edge of the water and lies there, half under, for minutes. */
    static final class Bask extends Goal {
        private final SarcosuchusEntity dino;
        private @Nullable BlockPos spot;
        private int lie;

        Bask(SarcosuchusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.getTarget() != null || dino.getRandom().nextInt(dino.atBank() ? 400 : 40) != 0) {
                return false;
            }
            spot = dino.atBank() && dino.getRandom().nextInt(3) > 0 ? dino.blockPosition() : find();
            return spot != null;
        }

        private @Nullable BlockPos find() {
            Level level = dino.level();
            for (int i = 0; i < 40; i++) {
                BlockPos pos = dino.blockPosition().offset(dino.getRandom().nextInt(33) - 16, dino.getRandom().nextInt(7) - 3, dino.getRandom().nextInt(33) - 16);
                if (level.getFluidState(pos).is(FluidTags.WATER) && !level.getFluidState(pos.above()).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir()
                        && SarcosuchusEntity.bank(pos, level)) {
                    return pos;
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.getTarget() == null && spot != null && lie < 1400;
        }

        @Override
        public void start() {
            lie = 0;
            dino.getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.0);
        }

        @Override
        public void tick() {
            if (dino.blockPosition().distManhattan(spot) <= 2 || dino.getNavigation().isDone()) {
                dino.getNavigation().stop();
                lie += 1;
            }
        }

        @Override
        public void stop() {
            spot = null;
        }
    }

    // --- Baryonyx ------------------------------------------------------------------------------------------------------

    private static void baryonyx(BaryonyxEntity dino) {
        commonHunter(dino);
        dino.goalSelector.addGoal(2, new Bite(dino, 1.35, 2.8));
        dino.goalSelector.addGoal(5, new Fish(dino));
        dino.goalSelector.addGoal(6, new RandomStrollGoal(dino, 0.8) {
            @Override
            public boolean canUse() {
                return wanders(dino) && super.canUse();
            }
        });
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 12.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));
        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino).setAlertOthers());
        dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
    }

    /** Flight from big hunters, panic when small or hurt, and the tame life: troughs, following, staying. */
    private static void commonHunter(PackHunterEntity dino) {
        dino.goalSelector.addGoal(1, new AvoidEntityGoal<>(dino, ApexPredatorEntity.class, 15, 1.3, 1.6, hunter -> !dino.isTame() || !HerdDefendGoal.harmless(hunter)));
        dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.5) {
            @Override
            protected boolean shouldPanic() {
                return (dino.young() || dino.getHealth() < dino.getMaxHealth() * 0.25F || dino.isOnFire()) && super.shouldPanic();
            }
        });
        dino.goalSelector.addGoal(4, new TroughGoal(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Stay(dino));
    }

    /** Close in and bite, again and again. */
    static final class Bite extends Goal {
        private final PackHunterEntity dino;
        private final double speed;
        private final double reach;
        private int rest;

        Bite(PackHunterEntity dino, double speed, double reach) {
            this.dino = dino;
            this.speed = speed;
            this.reach = reach;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = dino.getTarget();
            return target != null && target.isAlive() && !dino.young();
        }

        @Override
        public void start() {
            dino.setMood(Mood.HUNT);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            dino.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = dino.getTarget();
            if (target == null) {
                return;
            }
            rest--;
            dino.getLookControl().setLookAt(target, 30, 30);
            double gap = dino.distanceTo(target) - target.getBbWidth() / 2;
            if (gap < reach && rest <= 0 && dino.action() == Action.NONE) {
                dino.startAction(Action.BITE);
                rest = 22;
            } else if (gap >= reach - 0.6 && dino.tickCount % 8 == 0) {
                dino.getNavigation().moveTo(target, speed);
            }
        }
    }

    /** Wades into the shallows to stand and watch the water; a fish that comes close is snatched. */
    static final class Fish extends Goal {
        private final BaryonyxEntity dino;
        private @Nullable AbstractFish fish;
        private @Nullable BlockPos wade;
        private int ticks;
        private int caught;

        Fish(BaryonyxEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.getTarget() != null || dino.young() || !wanders(dino) || dino.getRandom().nextInt(30) != 0) {
                return false;
            }
            fish = dino.level().getEntitiesOfClass(AbstractFish.class, dino.getBoundingBox().inflate(14, 6, 14), LivingEntity::isAlive).stream()
                    .min(java.util.Comparator.comparingDouble(dino::distanceToSqr)).orElse(null);
            wade = fish == null && dino.getRandom().nextInt(3) == 0 ? shallows() : null;
            return fish != null || wade != null;
        }

        /** Water one block deep, with dry ground under it. */
        private @Nullable BlockPos shallows() {
            Level level = dino.level();
            for (int i = 0; i < 40; i++) {
                BlockPos pos = dino.blockPosition().offset(dino.getRandom().nextInt(25) - 12, dino.getRandom().nextInt(7) - 3, dino.getRandom().nextInt(25) - 12);
                if (level.getFluidState(pos).is(FluidTags.WATER) && level.getBlockState(pos.above()).isAir()
                        && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                    return pos;
                }
            }
            return null;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.getTarget() == null && ticks < (fish != null ? 300 : 600) && (fish != null ? fish.isAlive() : wade != null);
        }

        @Override
        public void start() {
            ticks = 0;
            caught = -1;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (fish != null) {
                dino.getLookControl().setLookAt(fish, 30, 30);
                double gap = dino.distanceTo(fish);
                if (caught >= 0) {
                    if (++caught == 6) {
                        dino.catchFish(fish);
                    }
                } else if (gap < 3.2 && dino.action() == Action.NONE) {
                    dino.startAction(Action.BITE);
                    caught = 0;
                } else if (ticks % 10 == 0) {
                    dino.getNavigation().moveTo(fish, 1.1);
                }
                return;
            }
            if (dino.blockPosition().distManhattan(wade) > 2) {
                if (ticks % 20 == 1) {
                    dino.getNavigation().moveTo(wade.getX() + 0.5, wade.getY(), wade.getZ() + 0.5, 0.9);
                }
                return;
            }
            dino.getNavigation().stop();
            if (ticks % 140 == 0 && dino.action() == Action.NONE) {
                dino.startAction(Action.GRAZE);     // head down over the water, watching
            }
        }

        @Override
        public void stop() {
            fish = null;
            wade = null;
        }
    }

    // --- Dilophosaurus -------------------------------------------------------------------------------------------------

    private static void dilophosaurus(DilophosaurusEntity dino) {
        commonHunter(dino);
        dino.goalSelector.addGoal(2, new Skirmish(dino));
        dino.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(dino, 0.85) {
            @Override
            public boolean canUse() {
                return (dino.isTame() ? dino.order() == Bond.Order.WANDER : dino.leader() == dino) && super.canUse();
            }
        });
        dino.goalSelector.addGoal(5, new PackFollowGoal(dino));
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 16.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));
        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino).setAlertOthers());
        dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
        dino.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(dino, Player.class, 40, true, false,
                (prey, level) -> !dino.isTame() && dino.distanceTo(prey) < 14));
        dino.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(dino, net.minecraft.world.entity.animal.Animal.class, 400, true, false,
                (prey, level) -> prey.getBbHeight() < 1.2 && (!dino.isTame() || dino.order() == Bond.Order.WANDER && !dino.bond().hungry())));
    }

    /** Frill out and a hiss, spit from a few blocks, dart in for one bite, back off, and again. */
    static final class Skirmish extends Goal {
        private enum Step { CLOSE, SHOW, SPIT, DART, BACK }

        private final DilophosaurusEntity dino;
        private Step step = Step.CLOSE;
        private int ticks;
        private boolean bit;

        Skirmish(DilophosaurusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = dino.getTarget();
            return target != null && target.isAlive() && !dino.young();
        }

        @Override
        public void start() {
            go(Step.CLOSE);
            dino.setMood(Mood.HUNT);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            dino.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void go(Step next) {
            step = next;
            ticks = 0;
            bit = false;
        }

        @Override
        public void tick() {
            LivingEntity target = dino.getTarget();
            if (target == null) {
                return;
            }
            ticks++;
            double gap = dino.distanceTo(target) - target.getBbWidth() / 2;
            boolean sees = dino.hasLineOfSight(target);
            if (step != Step.BACK) {
                dino.getLookControl().setLookAt(target, 30, 30);
            }
            switch (step) {
                case CLOSE -> {
                    if (gap < 8 && sees && dino.canSpit()) {
                        dino.getNavigation().stop();
                        dino.startAction(Action.WARN);
                        go(Step.SHOW);
                    } else if (gap < 8 || ticks > 160) {
                        go(Step.DART);
                    } else if (ticks % 10 == 1) {
                        dino.getNavigation().moveTo(target, 1.15);
                    }
                }
                case SHOW -> {
                    turn(target);
                    if (ticks > 24) {
                        if (gap > 2.5 && gap < 10 && sees) {
                            dino.startAction(Action.SPIT);
                            go(Step.SPIT);
                        } else {
                            go(Step.DART);
                        }
                    }
                }
                case SPIT -> {
                    turn(target);
                    if (ticks > Action.SPIT.ticks) {
                        go(Step.DART);
                    }
                }
                case DART -> {
                    if (gap < 2.2 && !bit && dino.action() == Action.NONE) {
                        dino.startAction(Action.BITE);
                        bit = true;
                    } else if (bit && ticks > 0 && dino.action() == Action.NONE) {
                        go(Step.BACK);
                    } else if (ticks % 6 == 1) {
                        dino.getNavigation().moveTo(target, 1.7);
                    }
                    if (ticks > 120) {
                        go(Step.BACK);
                    }
                }
                case BACK -> {
                    if (ticks == 1) {
                        Vec3 away = DefaultRandomPos.getPosAway(dino, 12, 4, target.position());
                        if (away != null) {
                            dino.getNavigation().moveTo(away.x, away.y, away.z, 1.6);
                        }
                    }
                    if (ticks > 50 + dino.getId() % 30) {
                        go(Step.CLOSE);
                    }
                }
            }
        }

        private void turn(LivingEntity target) {
            Vec3 to = target.position().subtract(dino.position());
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 12));
            dino.yBodyRot = dino.getYRot();
        }
    }

    // --- Oviraptor -----------------------------------------------------------------------------------------------------

    /** Creeps up to a nest, takes an egg, and runs. */
    static final class Raid extends Goal {
        private static final int LOOKS = 16;

        private final OviraptorEntity dino;
        private @Nullable BlockPos nest;
        private int ticks;
        private boolean got;

        Raid(OviraptorEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean free() {
            return dino.isTame() ? dino.order() == Bond.Order.FOLLOW && dino.bond().friend() != null && dino.distanceTo(dino.bond().friend()) < 24 : true;
        }

        @Override
        public boolean canUse() {
            if (!dino.wantsEggs() || !free() || dino.getRandom().nextInt(20) != 0) {
                return false;
            }
            nest = find();
            if (nest == null) {
                dino.rested();
            }
            return nest != null;
        }

        private @Nullable BlockPos find() {
            BlockPos at = dino.blockPosition();
            BlockPos best = null;
            for (BlockPos pos : BlockPos.betweenClosed(at.offset(-LOOKS, -5, -LOOKS), at.offset(LOOKS, 5, LOOKS))) {
                if (dino.mayRaid(pos) && (best == null || pos.distSqr(at) < best.distSqr(at))) {
                    best = pos.immutable();
                }
            }
            return best;
        }

        @Override
        public boolean canContinueToUse() {
            return nest != null && ticks < 400 && (got ? ticks < 120 : dino.mayRaid(nest)) && dino.alarm() == null;
        }

        @Override
        public void start() {
            ticks = 0;
            got = false;
            dino.setMood(Mood.STALK);
        }

        @Override
        public void stop() {
            dino.setMood(Mood.CALM);
            if (!got) {
                dino.rested();
            }
            nest = null;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            ticks++;
            if (got) {
                return;
            }
            dino.getLookControl().setLookAt(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5);
            if (dino.position().distanceTo(Vec3.atBottomCenterOf(nest)) < 1.6) {
                dino.takeEgg(nest);
                got = true;
                ticks = 0;
                dino.setMood(Mood.CALM);
                Vec3 away = DefaultRandomPos.getPosAway(dino, 16, 5, Vec3.atCenterOf(nest));
                if (away != null) {
                    dino.getNavigation().moveTo(away.x, away.y, away.z, 1.8);
                }
            } else if (ticks % 10 == 1) {
                dino.getNavigation().moveTo(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, 0.85);
            }
        }
    }

    // --- Pachycephalosaurus --------------------------------------------------------------------------------------------

    /** Two males show off: they back apart, stamp, run at each other and meet dome to dome with a crack. */
    static final class Spar extends Goal {
        private final PachycephalosaurusEntity dino;
        private int ticks;
        private boolean done;

        Spar(PachycephalosaurusEntity dino) {
            this.dino = dino;
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (dino.rival() != null) {
                return true;
            }
            if (!dino.showy() || dino.getRandom().nextInt(200) != 0) {
                return false;
            }
            PachycephalosaurusEntity other = dino.level().getEntitiesOfClass(PachycephalosaurusEntity.class, dino.getBoundingBox().inflate(14, 4, 14),
                    one -> one != dino && one.showy() && one.rival() == null && dino.hasLineOfSight(one)).stream().findFirst().orElse(null);
            if (other == null) {
                return false;
            }
            dino.challenge(other);
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return dino.rival() != null && !done && ticks < 200 && dino.alarm() == null && dino.getTarget() == null && !dino.isVehicle();
        }

        @Override
        public void start() {
            ticks = 0;
            done = false;
        }

        @Override
        public void stop() {
            dino.showOver();
            dino.setMood(Mood.CALM);
            dino.getNavigation().stop();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            PachycephalosaurusEntity rival = dino.rival();
            if (rival == null) {
                return;
            }
            ticks++;
            double gap = dino.distanceTo(rival);
            dino.getLookControl().setLookAt(rival, 30, 30);
            if (ticks < 50) {           // back apart
                if (gap < 7 && ticks % 10 == 1) {
                    Vec3 away = DefaultRandomPos.getPosAway(dino, 5, 2, rival.position());
                    if (away != null) {
                        dino.getNavigation().moveTo(away.x, away.y, away.z, 1.0);
                    }
                }
                return;
            }
            Vec3 to = rival.position().subtract(dino.position());
            float yaw = (float) Math.toDegrees(Math.atan2(-to.x, to.z));
            if (ticks < 80) {           // turn, stamp, head down
                dino.getNavigation().stop();
                dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 10));
                dino.yBodyRot = dino.getYRot();
                if (ticks == 58 && dino.action() == Action.NONE) {
                    dino.startAction(Action.WARN);
                }
                return;
            }
            dino.setMood(Mood.CHARGE);
            dino.setYRot(Mth.approachDegrees(dino.getYRot(), yaw, 6));
            dino.yBodyRot = dino.getYRot();
            dino.getMoveControl().setWantedPosition(rival.getX(), rival.getY(), rival.getZ(), 1.9);
            if (gap < 1.4 + dino.getBbWidth()) {
                if (rival.action() != Action.GORE) {       // whoever gets there first; the other is already reeling
                    dino.clash(rival);
                }
                done = true;
            }
        }
    }
}
