package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.Bond;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HerdGrazerEntity;
import com.xdenside.dinosaurs.entity.dinosaur.HerdStyle;
import com.xdenside.dinosaurs.home.TroughBlock;
import com.xdenside.dinosaurs.home.TroughBlockEntity;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** A tame animal that is getting hungry walks to a trough close by and eats. One that was told to stay goes back afterwards. */
final class TroughGoal extends Goal {
    private static final int REACH = 18;
    private static final int MEAL = 60;
    private static final int PATIENCE = 400;

    private final CompanionEntity dino;
    private BlockPos trough;
    private Vec3 place;
    private int eating;
    private int ticks;
    private int lookAgain;
    private boolean done;

    TroughGoal(CompanionEntity dino) {
        this.dino = dino;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean free() {
        return dino.isTame() && dino.grounded() && !dino.isVehicle() && dino.getTarget() == null && !dino.isInWater();
    }

    private boolean leftBehind() {
        Player friend = dino.bond().friend();
        return dino.order() == Bond.Order.FOLLOW && friend != null && dino.distanceTo(friend) > 24;
    }

    @Override
    public boolean canUse() {
        if (dino.tickCount < lookAgain || !free() || !dino.bond().peckish() || leftBehind()) {
            return false;
        }
        lookAgain = dino.tickCount + 60 + dino.getRandom().nextInt(40);
        trough = find();
        return trough != null;
    }

    private @Nullable BlockPos find() {
        BlockPos here = dino.blockPosition();
        BlockPos best = null;
        for (BlockPos pos : BlockPos.betweenClosed(here.offset(-REACH, -4, -REACH), here.offset(REACH, 4, REACH))) {
            if ((best == null || pos.distSqr(here) < best.distSqr(here)) && dino.level().getBlockState(pos).getBlock() instanceof TroughBlock
                    && dino.level().getBlockEntity(pos) instanceof TroughBlockEntity box && box.feeds(dino.bond())) {
                best = pos.immutable();
            }
        }
        return best;
    }

    @Override
    public boolean canContinueToUse() {
        return free() && ticks < PATIENCE && !leftBehind() && (!done || dino.order() == Bond.Order.STAY && dino.position().distanceTo(place) > 1.5);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        place = dino.position();
        eating = 0;
        ticks = 0;
        done = false;
        dino.startAction(Action.NONE);
    }

    @Override
    public void tick() {
        ticks++;
        if (done) {
            if (ticks % 10 == 1) {
                dino.getNavigation().moveTo(place.x, place.y, place.z, 1);
            }
            return;
        }
        Vec3 at = Vec3.atBottomCenterOf(trough);
        Vec3 to = at.subtract(dino.position());
        dino.getLookControl().setLookAt(at.x, at.y + 0.5, at.z, 10, 40);
        if (eating == 0) {
            double reach = Math.max(1.9, Math.min(dino.mouth(), dino.species().width() * 0.5 + 1.8) * dino.getScale() + 0.7);
            if (to.horizontalDistance() < reach) {
                eating = MEAL;
                dino.getNavigation().stop();
            } else if (ticks % 10 == 1) {
                dino.getNavigation().moveTo(at.x, at.y, at.z, 1.05);
            }
            return;
        }
        dino.setYRot(Mth.approachDegrees(dino.getYRot(), (float) Math.toDegrees(Math.atan2(-to.x, to.z)), 6));
        dino.yBodyRot = dino.getYRot();
        eating--;
        if (eating == MEAL - 12) {
            boolean grazer = dino instanceof HerdGrazerEntity;
            // A giant grazes in the treetops, but drinks with its head down.
            dino.startAction(!grazer ? Action.BITE : ((HerdGrazerEntity) dino).style().temper() == HerdStyle.Temper.IGNORES ? Action.DRINK : Action.GRAZE);
        }
        if (eating == 12) {
            ItemStack mouthful = dino.level().getBlockEntity(trough) instanceof TroughBlockEntity box ? box.mouthful(dino.bond()) : ItemStack.EMPTY;
            if (!mouthful.isEmpty()) {
                dino.bond().eat(mouthful);
            }
        }
        if (eating == 0) {
            done = true;
            ticks = 0;
        }
    }

    @Override
    public void stop() {
        trough = null;
        dino.getNavigation().stop();
    }
}
