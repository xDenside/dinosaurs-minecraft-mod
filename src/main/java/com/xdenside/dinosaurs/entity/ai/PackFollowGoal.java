package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.PackHunterEntity;
import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;

/** Keeps a calm pack together: everyone trots after the leader. */
final class PackFollowGoal extends Goal {
    private final PackHunterEntity raptor;
    private int repath;

    PackFollowGoal(PackHunterEntity raptor) {
        this.raptor = raptor;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return !raptor.isTame() && raptor.leader() != raptor && raptor.distanceTo(raptor.leader()) > 7;
    }

    @Override
    public boolean canContinueToUse() {
        return raptor.leader() != raptor && raptor.distanceTo(raptor.leader()) > 3.5 + raptor.rank();
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void tick() {
        if (--repath <= 0) {
            repath = adjustedTickDelay(12);
            raptor.getNavigation().moveTo(raptor.leader(), raptor.distanceTo(raptor.leader()) > 14 ? 1.3 : 0.95);
        }
    }

    @Override
    public void stop() {
        raptor.getNavigation().stop();
    }
}
