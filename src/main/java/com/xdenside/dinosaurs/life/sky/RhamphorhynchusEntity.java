package com.xdenside.dinosaurs.life.sky;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Rhamphorhynchus, a small long-tailed pterosaur. They come in flocks of five to nine that wheel over the sea cliffs, headlands,
 * beaches and the big lakes by day; now and then one drops to skim the water and comes up with a fish. The flock is cheap boids:
 * every bird circles the flock's own drifting middle (the same for all of them, worked out from the flock's seed and the clock),
 * keeps apart from the nearest few and turns with them. Nobody tames them; they go once nobody is near.
 */
public class RhamphorhynchusEntity extends AmbientCreature {
    private static final EntityDataAccessor<Integer> FISH = SynchedEntityData.defineId(RhamphorhynchusEntity.class, EntityDataSerializers.INT);
    static final double SPEED = 0.42;
    private static final double SHY = 7;

    /** Where the flock was made, and its seed: the same in all of its birds. */
    private Vec3 home = Vec3.ZERO;
    private int flock;
    private List<RhamphorhynchusEntity> near = List.of();
    /** Counts down through a dive to the water and the climb back. */
    private int skim;
    private double water;

    public RhamphorhynchusEntity(EntityType<? extends RhamphorhynchusEntity> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4).add(Attributes.FLYING_SPEED, 0.6);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(FISH, 0);
    }

    /** Ticks it still carries a fish in its beak. */
    public int fish() {
        return entityData.get(FISH);
    }

    public void joinFlock(Vec3 home, int seed) {
        this.home = home;
        this.flock = seed;
    }

    public int flock() {
        return flock;
    }

    /** The flock's middle at a game time: drifts round where it was made, 18 blocks either way. */
    public Vec3 middle(long time) {
        double t = time + (flock & 1023) * 37;
        return home.add(Math.sin(t * 0.0011 + flock) * 18, Math.sin(t * 0.004) * 2, Math.cos(t * 0.0008 + flock * 1.7) * 18);
    }

    private double radius() {
        return 9 + Math.floorMod(flock, 5);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        // Day fliers: after dark, with nobody near, they are simply gone.
        if (level.isDarkOutside() && random.nextInt(200) == 0 && level.getNearestPlayer(this, 32) == null) {
            discard();
            return;
        }
        if (home == Vec3.ZERO) {
            joinFlock(position(), random.nextInt(100000));
        }
        if ((tickCount + getId()) % 6 == 0) {
            near = level.getEntitiesOfClass(RhamphorhynchusEntity.class, getBoundingBox().inflate(8, 4, 8), bird -> bird != this && bird.flock == flock);
        }
        Vec3 pos = position();
        Vec3 middle = middle(level.getGameTime());
        Vec3 rel = new Vec3(pos.x - middle.x, 0, pos.z - middle.z);
        double dist = Math.max(0.5, rel.length());
        double turn = (flock & 1) == 0 ? 1 : -1;
        Vec3 want = new Vec3(-rel.z / dist * turn, 0, rel.x / dist * turn)
                .add(rel.scale(-1 / dist * Mth.clamp((dist - radius()) * 0.12, -0.8, 0.8)));
        double height = middle.y + Math.sin(tickCount * 0.03 + getId()) * 2;
        want = want.add(0, Mth.clamp((height - pos.y) * 0.08, -0.5, 0.5), 0);

        // The flock: apart from the nearest, along with them, towards them.
        if (!near.isEmpty()) {
            Vec3 apart = Vec3.ZERO;
            Vec3 along = Vec3.ZERO;
            Vec3 middleOfThem = Vec3.ZERO;
            int count = 0;
            for (RhamphorhynchusEntity bird : near) {
                if (!bird.isAlive()) {
                    continue;
                }
                Vec3 off = pos.subtract(bird.position());
                double d = off.length();
                if (d < 1.8 && d > 1e-3) {
                    apart = apart.add(off.scale((1.8 - d) / d));
                }
                along = along.add(bird.getDeltaMovement());
                middleOfThem = middleOfThem.add(bird.position());
                count++;
            }
            if (count > 0) {
                want = want.add(apart.scale(0.9)).add(along.scale(1.0 / count / SPEED * 0.5))
                        .add(middleOfThem.scale(1.0 / count).subtract(pos).scale(0.025));
            }
        }

        Player player = level.getNearestPlayer(getX(), getY(), getZ(), SHY, p -> !p.isSpectator());
        if (player != null) {
            Vec3 away = pos.subtract(player.position());
            want = want.add(away.normalize().scale(1.2)).add(0, 0.5, 0);
            skim = 0;
        }

        // A dive for a fish: down to the water, a splash, and up again.
        if (skim == 0 && fish() == 0 && player == null && random.nextInt(700) == 0) {
            BlockPos column = BlockPos.containing(pos.add(getDeltaMovement().scale(20)));
            if (level.hasChunkAt(column)) {
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, column.getX(), column.getZ());
                if (level.getFluidState(column.atY(top - 1)).is(FluidTags.WATER) && pos.y - top < 24) {
                    skim = 70;
                    water = top;
                }
            }
        }
        if (skim > 0) {
            skim--;
            if (skim > 35) {
                want = new Vec3(want.x, Mth.clamp((water + 0.4 - pos.y) * 0.12, -0.7, 0.2), want.z);
                if (pos.y - water < 0.9) {
                    skim = 35;
                    entityData.set(FISH, 160);
                    level.sendParticles(ParticleTypes.SPLASH, getX(), water + 0.1, getZ(), 12, 0.3, 0.05, 0.3, 0.1);
                    level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.AMBIENT, 0.15F, 1.6F);
                }
            } else {
                want = want.add(0, 0.5, 0);
            }
        } else if (fish() > 0) {
            entityData.set(FISH, fish() - 1);
        }

        // Never into the land: rise over whatever is ahead.
        Vec3 ahead = pos.add(getDeltaMovement().scale(10));
        BlockPos aheadColumn = BlockPos.containing(ahead);
        if (level.hasChunkAt(aheadColumn)) {
            int ground = level.getHeight(Heightmap.Types.MOTION_BLOCKING, aheadColumn.getX(), aheadColumn.getZ());
            if (ground + (skim > 35 ? 0 : 4) > pos.y) {
                want = want.add(0, 0.8, 0);
            }
        }

        double fast = SPEED * (skim > 35 ? 1.15 : player != null ? 1.3 : 1);
        Vec3 velocity = want.lengthSqr() > 1e-4 ? want.normalize().scale(fast) : Vec3.ZERO;
        Vec3 move = getDeltaMovement();
        Vec3 next = move.add(velocity.subtract(move).scale(0.12));
        setDeltaMovement(next);
        float yaw = (float) (Mth.atan2(next.z, next.x) * Mth.RAD_TO_DEG) - 90;
        setYRot(getYRot() + Mth.wrapDegrees(yaw - getYRot()) * 0.5F);
        setXRot((float) (-Mth.atan2(next.y, next.horizontalDistance()) * Mth.RAD_TO_DEG) * 0.7F);
        yBodyRot = yHeadRot = getYRot();
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (isInWater() || isInLava())) {
            setDeltaMovement(getDeltaMovement().add(0, 0.25, 0));
        }
    }

    @Override
    public boolean isFlapping() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distSqr) {
        // a flock watched from across a bay stays whole; far off, it goes
        return distSqr > 72 * 72;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putDouble("HomeX", home.x);
        output.putDouble("HomeY", home.y);
        output.putDouble("HomeZ", home.z);
        output.putInt("Flock", flock);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (input.getInt("Flock").isPresent()) {
            joinFlock(new Vec3(input.getDoubleOr("HomeX", getX()), input.getDoubleOr("HomeY", getY()), input.getDoubleOr("HomeZ", getZ())), input.getIntOr("Flock", 0));
        }
    }

    @Override
    protected float getSoundVolume() {
        return 0.25F;
    }

    @Override
    public float getVoicePitch() {
        return 1.7F + random.nextFloat() * 0.3F;
    }

    @Override
    public int getAmbientSoundInterval() {
        return 900;
    }

    @Override
    protected @Nullable SoundEvent getAmbientSound() {
        return random.nextInt(4) == 0 ? SoundEvents.PARROT_AMBIENT : null;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PARROT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PARROT_DEATH;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    protected void pushEntities() {
    }

    @Override
    protected void checkFallDamage(double ya, boolean onGround, BlockState onState, BlockPos pos) {
    }

    @Override
    protected Entity.MovementEmission getMovementEmission() {
        return Entity.MovementEmission.NONE;
    }

    @Override
    public boolean isIgnoringBlockTriggers() {
        return true;
    }
}
