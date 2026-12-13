package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.ApexPredatorEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Mood;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.phys.Vec3;

/** Fresh meat on the ground matters more to a wild hunter than whoever threw it. While it eats, people can slip away. */
final class MeatGoal extends Goal {
    private static final double SMELLS = 22;
    private static final int MEAL = 100;
    private static final int HUNGRY_AGAIN = 700;

    private final ApexPredatorEntity dino;
    private ItemEntity meat;
    private int eating;
    private int ticks;
    private int nextMeal;
    private int lookAgain;

    MeatGoal(ApexPredatorEntity dino) {
        this.dino = dino;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dino.isTame() || dino.tickCount < nextMeal || dino.tickCount < lookAgain || dino.mood() == Mood.CHARGE || dino.action() == Action.STUNNED) {
            return false;
        }
        lookAgain = dino.tickCount + 8;
        meat = dino.level().getEntitiesOfClass(ItemEntity.class, dino.getBoundingBox().inflate(SMELLS, 6, SMELLS),
                item -> item.isAlive() && item.onGround() && item.getItem().is(Bond.food(dino.species()))).stream().min(Comparator.comparingDouble(dino::distanceToSqr)).orElse(null);
        return meat != null;
    }

    @Override
    public boolean canContinueToUse() {
        return eating > 0 || meat != null && meat.isAlive() && ticks < 260;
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
        dino.startAction(Action.NONE);
    }

    @Override
    public void tick() {
        Vec3 to = meat.position().subtract(dino.position());
        dino.getLookControl().setLookAt(meat.getX(), meat.getY(), meat.getZ(), 10, 40);
        if (eating == 0) {
            if (to.horizontalDistance() < dino.mouth() + 0.6) {
                eating = MEAL;
                dino.getNavigation().stop();
            } else if (ticks++ % 8 == 0) {
                dino.getNavigation().moveTo(meat, 1.2);
            }
            return;
        }
        eating--;
        dino.setYRot(Mth.approachDegrees(dino.getYRot(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 5));
        dino.yBodyRot = dino.getYRot();
        if (eating % 25 == 24) {
            dino.startAction(Action.BITE);
        }
        if (eating % 25 == 15 && meat.isAlive()) {
            ((ServerLevel) dino.level()).sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(meat.getItem())), meat.getX(), meat.getY() + 0.3, meat.getZ(), 14, 0.3, 0.2, 0.3, 0.08);
            dino.playSound(com.xdenside.dinosaurs.registry.ModSounds.TYRANNOSAURUS_BITE.get(), 0.9F, dino.getVoicePitch());
            if (eating < 25) {
                meat.discard();
                dino.ate();
            }
        }
    }

    @Override
    public void stop() {
        nextMeal = dino.tickCount + (eating == 0 && meat != null && !meat.isAlive() ? HUNGRY_AGAIN : 100);
        meat = null;
        eating = 0;
        dino.getNavigation().stop();
    }
}
