package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * The Iguanodon: a big, calm plant eater that walks on four legs to graze and rises onto two to look about. Each thumb is
 * a spike: hit it, or let a hunter at it, and it turns and stabs. Won with plants; carries two, the jump key rears it up
 * to stamp, the attack key stabs.
 */
public class IguanodonEntity extends TherizinosaurusEntity {
    public IguanodonEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.7);
        getAttribute(Attributes.ATTACK_KNOCKBACK).setBaseValue(0.8);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(6);
        xpReward = 12;
    }

    /** How far the thumb spike reaches from its middle. */
    @Override
    public double clawReach() {
        return 3.3 * getScale();
    }

    /** It does not mind people near its young; it only answers a blow. */
    @Override
    public boolean withYoung() {
        return false;
    }

    /** A stab with the thumb spike: whatever stands right in front is hurt and pushed back a little. Its rider and friends are spared. */
    @Override
    public void swipe(ServerLevel level) {
        boolean hit = false;
        double reach = clawReach();
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(reach, 1.5, reach), this::swats)) {
            if (near.distanceTo(this) > reach + near.getBbWidth() / 2) {
                continue;
            }
            Vec3 to = near.position().subtract(position());
            float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
            if (angle < 50) {
                doHurtTarget(level, near);
                Vec3 away = to.multiply(1, 0, 1).normalize();
                near.push(away.x * 0.6, 0.25, away.z * 0.6);
                near.syncVelocity = true;
                hit = true;
            }
        }
        playSound(hit ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_WEAK, 1.0F, 0.6F);
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.5F : 0.85F) + random.nextFloat() * 0.08F;
    }
}
