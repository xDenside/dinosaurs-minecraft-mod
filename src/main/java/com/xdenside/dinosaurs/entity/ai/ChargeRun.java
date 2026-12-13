package com.xdenside.dinosaurs.entity.ai;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** One nearly straight charge. Stepping aside at the last moment beats it; rock and tree trunks stun the charger. */
final class ChargeRun {
    enum Result { RUNNING, HIT, OVER }

    private static final int MAX_TICKS = 70;

    private final HeavyDinosaurEntity dino;
    private final double speed;
    private final double reach;
    private Vec3 heading;
    private int ticks;

    /** @param reach how far in front of its feet the teeth or horns are, in blocks */
    ChargeRun(HeavyDinosaurEntity dino, LivingEntity target, double speed, double reach) {
        this.dino = dino;
        this.speed = speed;
        this.reach = reach;
        this.heading = flat(target.position().subtract(dino.position()));
        dino.getNavigation().stop();
    }

    Result tick(LivingEntity target) {
        ticks++;
        Vec3 to = flat(target.position().subtract(dino.position()));
        double ahead = to.dot(heading);
        double gap = dino.distanceTo(target);
        if (ahead > 0.2) {
            heading = flat(heading.lerp(to, gap > 12 ? 0.06 : 0.015));      // commits once it is close
        }
        Vec3 goal = dino.position().add(heading.scale(8));
        dino.getMoveControl().setWantedPosition(goal.x, dino.getY(), goal.z, speed);
        dino.getLookControl().setLookAt(goal.x, dino.getEyeY() - 1.5, goal.z);

        ServerLevel level = (ServerLevel) dino.level();
        if (ticks > 6) {
            Vec3 front = dino.position().add(Vec3.directionFromRotation(0, dino.yBodyRot).scale(reach)).add(0, 2, 0);
            AABB danger = new AABB(front, front).inflate(1.7, 2.8, 1.7).minmax(dino.getBoundingBox().inflate(0.3));
            if (danger.intersects(target.getBoundingBox())) {
                dino.doHurtTarget(level, target);
                if (target.getBbWidth() < 2) {
                    target.push(heading.x * 0.9, 0.45, heading.z * 0.9);
                    target.syncVelocity = true;
                }
                return Result.HIT;
            }
        }
        if (dino.horizontalCollision && ticks > 8 && hitsSolid(level)) {
            dino.playSound(ModSounds.GIANT_CRASH.get(), 2.5F, 1.0F);
            dino.startAction(Action.STUNNED);
            return Result.OVER;
        }
        return ticks > MAX_TICKS || ahead < -0.1 && gap > 7 || !safeAhead(level) ? Result.OVER : Result.RUNNING;
    }

    /** Only things it cannot break stop it. */
    private boolean hitsSolid(ServerLevel level) {
        Vec3 front = dino.position().add(heading.scale(2.4));
        for (int y = 2; y < 4; y++) {
            for (int side = -1; side <= 1; side++) {
                BlockPos pos = BlockPos.containing(front.x - heading.z * side, dino.getY() + y, front.z + heading.x * side);
                BlockState state = level.getBlockState(pos);
                if (!state.getCollisionShape(level, pos).isEmpty() && !state.is(HeavyDinosaurEntity.BREAKS)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Never charges off a cliff, into deep water or into lava. */
    private boolean safeAhead(ServerLevel level) {
        Vec3 point = dino.position().add(heading.scale(3.5));
        BlockPos.MutableBlockPos pos = BlockPos.containing(point.x, dino.getY() + 2, point.z).mutable();
        for (int i = 0; i < 9; i++) {
            BlockState state = level.getBlockState(pos);
            if (state.getFluidState().is(FluidTags.LAVA)) {
                return false;
            }
            if (!state.getCollisionShape(level, pos).isEmpty()) {
                return true;
            }
            pos.move(0, -1, 0);
        }
        return false;
    }

    static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z).normalize();
    }
}
