package com.xdenside.dinosaurs.life;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jspecify.annotations.Nullable;

/**
 * A small hunter (the Compsognathus) that is not busy goes after the small prey close by: anything of the entity tag
 * {@code dinosaurs:small_prey}. A short chase, a snap, and it is gone; most of the time it gets away under a fern.
 */
public final class CritterHunt extends Goal {
    public static final TagKey<EntityType<?>> SMALL_PREY = TagKey.create(Registries.ENTITY_TYPE, DinosaursMod.id("small_prey"));
    private static final double SEES = 10;

    private final CompanionEntity hunter;
    private @Nullable LivingEntity prey;
    private int ticks;
    private int lookAgain;

    public CritterHunt(CompanionEntity hunter) {
        this.hunter = hunter;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    public static boolean prey(LivingEntity entity) {
        return entity.typeHolder().is(SMALL_PREY) && entity.isAlive();
    }

    @Override
    public boolean canUse() {
        if (hunter.tickCount < lookAgain || hunter.isTame() || hunter.young() || hunter.isVehicle() || !hunter.getMainHandItem().isEmpty()) {
            return false;
        }
        lookAgain = hunter.tickCount + 40 + hunter.getRandom().nextInt(40);
        prey = hunter.level().getEntitiesOfClass(LivingEntity.class, hunter.getBoundingBox().inflate(SEES, 3, SEES), CritterHunt::prey).stream()
                .min(Comparator.comparingDouble(hunter::distanceToSqr)).orElse(null);
        return prey != null;
    }

    @Override
    public void start() {
        ticks = 0;
    }

    @Override
    public boolean canContinueToUse() {
        return prey != null && prey.isAlive() && ticks < 160 && hunter.distanceToSqr(prey) < SEES * SEES * 2.5 && !hunter.isTame();
    }

    @Override
    public void tick() {
        if (prey == null) {
            return;
        }
        ticks++;
        hunter.getLookControl().setLookAt(prey, 30, 30);
        if (ticks % 5 == 1) {
            hunter.getNavigation().moveTo(prey, 1.5);
        }
        double reach = hunter.getBbWidth() * 0.8 + prey.getBbWidth() + 0.4;
        if (hunter.distanceToSqr(prey) < reach * reach && hunter.level() instanceof ServerLevel level) {
            prey.hurtServer(level, level.damageSources().mobAttack(hunter), 20);
            hunter.playSound(SoundEvents.FOX_BITE, 0.5F, 1.5F);
            hunter.heal(2);
            prey = null;
        }
    }

    @Override
    public void stop() {
        prey = null;
        hunter.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }
}
