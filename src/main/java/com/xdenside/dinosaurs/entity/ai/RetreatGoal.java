package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;

/** A hunter that lost against a herd limps away from it. */
final class RetreatGoal extends Goal {
    private final ApexPredatorEntity dino;

    RetreatGoal(ApexPredatorEntity dino) {
        this.dino = dino;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dino.retreating() && dino.getTarget() == null;
    }

    @Override
    public void tick() {
        if (!dino.getNavigation().isDone()) {
            return;
        }
        var herd = dino.level().getEntitiesOfClass(HerdGrazerEntity.class, dino.getBoundingBox().inflate(40, 12, 40));
        if (!herd.isEmpty()) {
            Vec3 away = DefaultRandomPos.getPosAway(dino, 24, 8, herd.getFirst().position());
            if (away != null) {
                dino.getNavigation().moveTo(away.x, away.y, away.z, 1.3);
            }
        }
    }
}
