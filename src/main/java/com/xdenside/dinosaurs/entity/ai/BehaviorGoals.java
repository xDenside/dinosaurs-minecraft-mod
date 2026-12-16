package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.BehaviorClass;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdStyle;
import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Builds a dinosaur's brain from its behavior class. Everyone gets the "daily life" basics
 * (swim, wander, look around), small prey flees, apex predators patrol and hunt, herds graze, drink and defend each other. Packs and sleep
 * arrive as goals in this package, switched on per class here.
 */
public final class BehaviorGoals {
    private BehaviorGoals() {}

    public static void addGoals(DinosaurEntity dino, DinosaurSpecies species) {
        dino.goalSelector.addGoal(0, new FloatGoal(dino) {
            @Override
            public boolean canUse() {
                return (!(dino instanceof CompanionEntity companion) || companion.grounded()) && super.canUse();
            }
        });

        if (BeastGoals.add(dino)) {
            return;
        }
        switch (species.behaviorClass()) {
            case HERD_GRAZER, ARMORED_TANK, GIANT -> {
                addHerdGoals((HerdGrazerEntity) dino);
                return;
            }
            case PACK_HUNTER -> {
                addPackGoals((PackHunterEntity) dino);
                return;
            }
            case SMALL_CRITTER -> {
                addHerdGoals((HerdGrazerEntity) dino);
                CompyGoals.add((com.xdenside.dinosaurs.entity.dinosaur.CompsognathusEntity) dino);
                return;
            }
            case RUNNER -> dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.6));
            case APEX_PREDATOR -> {
                addApexGoals((ApexPredatorEntity) dino);
                return;
            }
            case FLYER -> {
                addFlyerGoals((FlyerEntity) dino);
                return;
            }
            case SWIMMER -> {
                // They steer themselves through the water, see SwimmerEntity; on land they can only make for the sea.
                dino.goalSelector.addGoal(7, new RandomLookAroundGoal(dino) {
                    @Override
                    public boolean canUse() {
                        return !dino.isInWater() && super.canUse();
                    }
                });
                dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino));
                return;
            }
            default -> {
            }
        }

        dino.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(dino, 1.0));
        dino.goalSelector.addGoal(6, new LookAtPlayerGoal(dino, Player.class, 8.0F));
        dino.goalSelector.addGoal(7, new RandomLookAroundGoal(dino));
    }

    private static void addApexGoals(ApexPredatorEntity dino) {
        dino.goalSelector.addGoal(1, new MeatGoal(dino));
        dino.goalSelector.addGoal(2, new ApexHuntGoal(dino));
        dino.goalSelector.addGoal(3, new RetreatGoal(dino));
        dino.goalSelector.addGoal(3, new TroughGoal(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Stay(dino));
        dino.goalSelector.addGoal(5, new PatrolGoal(dino));
        dino.goalSelector.addGoal(6, new RandomLookAroundGoal(dino));

        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino));      // a mate joins in by itself, see ApexPredatorEntity.tick
        dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
        dino.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(dino, Player.class, 10, true, false, (prey, level) -> !dino.isTame() && !dino.full()));
        // Hungry only now and then, so it does not empty the valley.
        dino.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(dino, DinosaurEntity.class, 1200, true, false,
                (prey, level) -> !dino.isTame() && !dino.full() && prey instanceof DinosaurEntity other && !(prey instanceof ApexPredatorEntity) && !raised(prey) && other.getBbHeight() > 1
                        && other.species().behaviorClass() != BehaviorClass.GIANT && other.species().behaviorClass() != BehaviorClass.ARMORED_TANK));
    }

    /** In the air they steer themselves; this is for tame ones on the ground. */
    private static void addFlyerGoals(FlyerEntity dino) {
        dino.goalSelector.addGoal(3, new TroughGoal(dino));
        dino.goalSelector.addGoal(3, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Stay(dino));
        dino.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(dino, 0.8) {
            @Override
            public boolean canUse() {
                return dino.grounded() && dino.order() == Bond.Order.WANDER && super.canUse();
            }
        });
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 12.0F) {
            @Override
            public boolean canUse() {
                return dino.grounded() && super.canUse();
            }
        });
    }

    private static void addPackGoals(PackHunterEntity dino) {
        dino.goalSelector.addGoal(1, new AvoidEntityGoal<>(dino, ApexPredatorEntity.class, 15, 1.3, 1.6, hunter -> !dino.isTame() || !HerdDefendGoal.harmless(hunter)));
        dino.goalSelector.addGoal(2, new PackHuntGoal(dino));
        dino.goalSelector.addGoal(3, new PanicGoal(dino, 1.5) {
            @Override
            protected boolean shouldPanic() {
                return (dino.young() || dino.getHealth() < dino.getMaxHealth() * 0.3F || dino.isOnFire()) && super.shouldPanic();
            }
        });
        dino.goalSelector.addGoal(4, new CompanionGoals.Fetch(dino));
        dino.goalSelector.addGoal(4, new TroughGoal(dino));
        dino.goalSelector.addGoal(5, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(5, new CompanionGoals.Stay(dino));
        dino.goalSelector.addGoal(5, new PackFollowGoal(dino));
        dino.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(dino, 0.85) {
            @Override
            public boolean canUse() {
                return (dino.isTame() ? dino.order() == Bond.Order.WANDER : dino.leader() == dino) && super.canUse();
            }
        });
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 20.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));

        dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino).setAlertOthers());
        dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
        dino.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(dino, Player.class, 30, true, false, (prey, level) -> !dino.isTame()));
        dino.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(dino, HerdGrazerEntity.class, 900, true, false,
                (prey, level) -> !dino.isTame() && prey instanceof HerdGrazerEntity other && !raised(prey) && (other.young() && other.getBbHeight() < 3 || other.style().temper() == HerdStyle.Temper.FLEES)));
        dino.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(dino, net.minecraft.world.entity.animal.Animal.class, 400, true, false,
                (prey, level) -> prey.getBbHeight() < 1.5 && (!dino.isTame() || dino.order() == Bond.Order.WANDER && !dino.bond().hungry())));
    }

    static void addHerdGoals(HerdGrazerEntity dino) {
        HerdStyle.Temper temper = dino.style().temper();
        dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.7) {
            @Override
            protected boolean shouldPanic() {
                return (dino.young() || dino.isOnFire()) && super.shouldPanic();
            }
        });
        switch (temper) {
            case FLEES -> dino.goalSelector.addGoal(2, new HerdLifeGoals.Flee(dino));
            case IGNORES -> dino.goalSelector.addGoal(2, new HerdLifeGoals.Stomp(dino));
            case WHIPS -> dino.goalSelector.addGoal(2, new HerdLifeGoals.Whip(dino));
            default -> dino.goalSelector.addGoal(2, new HerdDefendGoal(dino));
        }
        dino.goalSelector.addGoal(1, new HerdLifeGoals.Stampede(dino));
        dino.goalSelector.addGoal(3, new TroughGoal(dino));
        dino.goalSelector.addGoal(3, new CompanionGoals.Follow(dino));
        dino.goalSelector.addGoal(3, new HerdLifeGoals.Drink(dino));
        dino.goalSelector.addGoal(4, new HerdLifeGoals.Follow(dino));
        dino.goalSelector.addGoal(4, new CompanionGoals.Stay(dino));
        dino.goalSelector.addGoal(5, new HerdLifeGoals.Graze(dino));
        dino.goalSelector.addGoal(6, new HerdLifeGoals.Lead(dino));
        dino.goalSelector.addGoal(6, new HerdLifeGoals.Migrate(dino));
        dino.goalSelector.addGoal(7, new LookAtPlayerGoal(dino, Player.class, 16.0F));
        dino.goalSelector.addGoal(8, new RandomLookAroundGoal(dino));

        if (temper == HerdStyle.Temper.FIGHTS || temper == HerdStyle.Temper.SWINGS) {
            dino.targetSelector.addGoal(1, new HurtByTargetGoal(dino).setAlertOthers());
            dino.targetSelector.addGoal(2, new CompanionGoals.StandBy(dino));
        }
    }

    /** Wild hunters leave hatchlings alone that stay with people; losing one would be no fun. */
    private static boolean raised(net.minecraft.world.entity.LivingEntity prey) {
        return prey instanceof CompanionEntity companion && companion.isTame() && companion.young();
    }
}
