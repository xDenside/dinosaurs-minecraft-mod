package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Kentrosaurus: the Stegosaurus' small, spiky cousin from the conifer valleys. Small herds; won with plants, never
 * ridden. It does not like anything at its back: stand behind it for a moment and the spiked tail comes round.
 */
public class KentrosaurusEntity extends HerdGrazerEntity {
    /** How long something may stand at its back before the tail comes round, in ticks. */
    public static final int PATIENCE = 20;
    /** How close behind it counts as crowding, in blocks from its middle. */
    public static final double CROWD = 3.6;

    private int crowded;

    public KentrosaurusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        xpReward = 10;
    }

    /** Whether this one stands close behind it, where the tail reaches. */
    public boolean behind(LivingEntity other) {
        Vec3 to = other.position().subtract(position());
        if (to.horizontalDistance() > CROWD * getScale() + other.getBbWidth() / 2 || Math.abs(to.y) > 2) {
            return false;
        }
        float angle = Math.abs(Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-to.x, to.z)) - yBodyRot));
        return angle > 110;
    }

    /** Something that has stood at its back long enough, or null; called every tick by its brain. */
    public @Nullable LivingEntity crowdedBy() {
        if (young()) {
            return null;
        }
        LivingEntity found = null;
        for (LivingEntity near : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(CROWD + 1, 1.5, CROWD + 1),
                other -> other != this && swats(other) && !(other instanceof net.minecraft.world.entity.player.Player player && (player.isCreative() || player.isSpectator())))) {
            if (behind(near)) {
                found = near;
                break;
            }
        }
        crowded = found == null ? Math.max(0, crowded - 2) : crowded + 1;
        return found != null && crowded >= PATIENCE ? found : null;
    }

    public void calmDown() {
        crowded = 0;
    }
}
