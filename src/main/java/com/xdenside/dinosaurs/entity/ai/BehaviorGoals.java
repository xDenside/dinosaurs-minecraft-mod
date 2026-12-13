package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Builds a dinosaur's brain from its behavior class. Phase 0 gives everyone the "daily life" basics
 * (swim, wander, look around) plus fleeing for prey classes. Hunting, herding, packs, sleep and drinking
 * arrive in later phases as goals in this package, switched on per class here.
 */
public final class BehaviorGoals {
    private BehaviorGoals() {}

    public static void addGoals(DinosaurEntity dino, DinosaurSpecies species) {
        dino.goalSelector.addGoal(0, new FloatGoal(dino));

        switch (species.behaviorClass()) {
            case RUNNER, HERD_GRAZER, SMALL_CRITTER -> dino.goalSelector.addGoal(1, new PanicGoal(dino, 1.6));
            default -> {
                // Predators, tanks, giants: attack and territory goals come in Phase 1.
            }
        }

        dino.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(dino, 1.0));
        dino.goalSelector.addGoal(6, new LookAtPlayerGoal(dino, Player.class, 8.0F));
        dino.goalSelector.addGoal(7, new RandomLookAroundGoal(dino));
    }
}
