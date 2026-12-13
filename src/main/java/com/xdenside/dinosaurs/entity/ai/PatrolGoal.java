package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;

/** Long walks round its territory, stopping now and then to smell the air. */
final class PatrolGoal extends WaterAvoidingRandomStrollGoal {
    private static final int TERRITORY = 90;
    private final ApexPredatorEntity dino;

    PatrolGoal(ApexPredatorEntity dino) {
        super(dino, 1.0);
        this.dino = dino;
        setInterval(60);
    }

    @Override
    public boolean canUse() {
        return dino.action() == Action.NONE && (!dino.isTame() || dino.order() == Bond.Order.WANDER) && super.canUse();
    }

    @Override
    protected Vec3 getPosition() {
        if (!dino.hasHome()) {
            dino.setHomeTo(dino.blockPosition(), TERRITORY);
        }
        Vec3 far = LandRandomPos.getPos(dino, 28, 8);
        return far != null ? far : super.getPosition();
    }

    @Override
    public void stop() {
        super.stop();
        if (!dino.isTame() && dino.getTarget() == null && dino.getRandom().nextInt(3) == 0) {
            dino.startAction(Action.SNIFF);
        }
    }
}
