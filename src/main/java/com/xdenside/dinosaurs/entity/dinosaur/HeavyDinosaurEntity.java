package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.registry.ModSounds;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.AnimationState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

/**
 * Everything the very big animals share: heavy turning, footfalls you can feel, and moves every player sees alike.
 * The server decides the {@link Mood} and the {@link Action}; both are synced.
 */
public abstract class HeavyDinosaurEntity extends DinosaurEntity {
    /** What the whole body is doing for a while. */
    public enum Mood { CALM, STALK, HUNT, CHARGE }      // herd animals use HUNT for "on guard"

    /** One-off moves, with their length in ticks. */
    public enum Action {
        NONE(0), ROAR(64), BITE(20), STUNNED(44), SNIFF(70), GRAZE(110), DRINK(120), WARN(48), GORE(20),
        /** Ankylosaurus tail. */
        SWING(28),
        /** A giant rears up and comes down. */
        STOMP(56),
        /** Ankylosaurus flat on the ground with its armour up. */
        BRACE(90),
        /** Raptors. */
        CALL(34), POUNCE(18),
        /** Gallimimus, with one long leg. */
        KICK(18),
        /** Sarcosuchus: a death roll with something in its jaws. */
        ROLL(40),
        /** Dilophosaurus: frill out, spits. */
        SPIT(24);

        public final int ticks;

        Action(int ticks) {
            this.ticks = ticks;
        }
    }

    public static final TagKey<Block> BREAKS = TagKey.create(Registries.BLOCK, DinosaursMod.id("big_predators_break"));
    private static final EntityDataAccessor<Integer> MOOD = SynchedEntityData.defineId(HeavyDinosaurEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(HeavyDinosaurEntity.class, EntityDataSerializers.INT);

    /** Set by the client: shakes the camera when a foot lands or a roar starts close by. Does nothing on a server. */
    public static Consumer<Shake> shaker = shake -> {};

    /** Set by the client: plays a footfall if it is close enough to hear. Does nothing on a server. */
    public static Stepper stepper = (dino, sound, volume, pitch) -> {};

    public interface Stepper {
        void step(HeavyDinosaurEntity dino, SoundEvent sound, float volume, float pitch);
    }

    public record Shake(Vec3 at, float strength, float range) {}

    private int actionTicks;

    // Client side, read by the renderer.
    public final AnimationState actionAnimation = new AnimationState();
    public float gait;
    public float gaitOld;
    public float stride;
    public float strideOld;
    public float run;
    public float runOld;
    /** 1 while somebody sits on it. */
    public float ridden;
    public float riddenOld;
    public float turn;
    public float turnOld;
    public float stalk;
    public float stalkOld;
    public float charge;
    public float chargeOld;

    public HeavyDinosaurEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        moveControl = new HeavyMoveControl(this);
        setPathfindingMalus(PathType.LEAVES, 2);
        getAttribute(Attributes.STEP_HEIGHT).setBaseValue(2.1);
        getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        getAttribute(Attributes.SAFE_FALL_DISTANCE).setBaseValue(9);
        getAttribute(Attributes.CAMERA_DISTANCE).setBaseValue(4 + species().height() * 1.6);
    }

    /** Magma does not burn through feet this thick; they live on the volcano. */
    @Override
    public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
        return source.is(DamageTypes.HOT_FLOOR) || super.isInvulnerableTo(level, source);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOOD, 0);
        builder.define(ACTION, 0);
    }

    public Mood mood() {
        return Mood.values()[entityData.get(MOOD)];
    }

    public void setMood(Mood mood) {
        entityData.set(MOOD, mood.ordinal());
    }

    public Action action() {
        return Action.values()[entityData.get(ACTION)];
    }

    public int actionTicks() {
        return actionTicks;
    }

    public void startAction(Action action) {
        entityData.set(ACTION, action.ordinal());
        actionTicks = 0;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (ACTION.equals(key) && level().isClientSide()) {
            actionTicks = 0;
            if (action() == Action.NONE) {
                actionAnimation.stop();
            } else {
                actionAnimation.start(tickCount);
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        Action action = action();
        if (action != Action.NONE) {
            actionTicks++;
            onActionTick(action, actionTicks);
            if (!level().isClientSide() && actionTicks >= action.ticks) {
                startAction(Action.NONE);
            }
        }
        if (level().isClientSide()) {
            tickBody();
        } else if (level() instanceof ServerLevel server && tickCount % 2 == 0 && smashes()) {
            smash(server);
        }
    }

    /** Runs on both sides for every tick of an action: sounds, shakes, hits. */
    protected void onActionTick(Action action, int tick) {}

    /** Blocks an adult covers in one full stride. */
    protected abstract float strideBlocks(float run);

    protected abstract int feet();

    /** Strength of one footfall, 0 to 1. */
    protected abstract float footWeight(float run);

    /** Distance walked drives the legs, so feet stay planted at any speed. */
    protected void tickBody() {
        gaitOld = gait;
        strideOld = stride;
        runOld = run;
        turnOld = turn;
        riddenOld = ridden;
        ridden = Mth.lerp(0.12F, ridden, isVehicle() ? 1 : 0);
        stalkOld = stalk;
        chargeOld = charge;
        double dx = getX() - xo;
        double dz = getZ() - zo;
        float moved = (float) Math.sqrt(dx * dx + dz * dz);
        stride = Mth.lerp(0.25F, stride, isAlive() ? Mth.clamp(moved / 0.05F, 0, 1) : 0);
        run = Mth.lerp(0.15F, run, Mth.clamp((moved - 0.17F) / 0.17F, 0, 1));
        turn = Mth.lerp(0.2F, turn, Mth.clamp(Mth.wrapDegrees(yBodyRot - yBodyRotO), -8, 8));
        stalk = Mth.lerp(0.08F, stalk, mood() == Mood.STALK ? 1 : 0);
        charge = Mth.lerp(0.15F, charge, mood() == Mood.CHARGE ? 1 : 0);
        gait += moved / (strideBlocks(run) * getScale());
        if (onGround() && stride > 0.3F && Mth.floor(gait * feet()) != Mth.floor(gaitOld * feet())) {
            footfall(footWeight(run) * (1 - 0.6F * stalk) * getScale());
        }
    }

    protected void footfall(float weight) {
        // Above 1 the volume no longer gets louder, it carries further: 16 blocks for each 1.
        stepper.step(this, ModSounds.GIANT_STEP.get(), 0.2F + weight * 5, 1.2F - weight * 0.4F + random.nextFloat() * 0.08F);
        shaker.accept(new Shake(position(), weight, 26));
    }

    /** Whether it pushes through leaves and planks right now. */
    protected boolean smashes() {
        return mood() != Mood.CALM;
    }

    protected boolean breaks(BlockState state) {
        return state.is(BREAKS);
    }

    /** Degrees per tick the body can swing round. */
    protected float turnLimit() {
        return switch (mood()) {
            case CHARGE -> 2.2F;
            case HUNT -> 9;
            default -> 5;
        };
    }

    /** Leaves, glass and planks do not stop a charging giant. */
    private void smash(ServerLevel level) {
        if (!horizontalCollision && mood() != Mood.CHARGE || !EventHooks.canEntityGrief(level, this)) {
            return;
        }
        Vec3 ahead = Vec3.directionFromRotation(0, yBodyRot).scale(1.2);
        AABB box = getBoundingBox().inflate(0.4, 0, 0.4).expandTowards(ahead);
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(box.minY + 0.1), Mth.floor(box.minZ),
                Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            BlockState state = level.getBlockState(pos);
            if (breaks(state)) {
                level.destroyBlock(pos, random.nextInt(4) == 0, this);
            }
        }
    }

    @Override
    public int getMaxHeadYRot() {
        return 50;
    }

    @Override
    public int getHeadRotSpeed() {
        return 6;
    }

    /** Only another giant can shove it; this also keeps a herd from standing inside itself. */
    @Override
    public void push(Entity entity) {
        if (shovedBy(entity)) {
            super.push(entity);
        }
    }

    protected boolean shovedBy(Entity entity) {
        return entity instanceof HeavyDinosaurEntity;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        // Footfalls are timed to the animation in tickBody().
    }

    /** Eight tons do not turn on the spot: limits how fast the body can swing round. */
    private static final class HeavyMoveControl extends MoveControl {
        private final HeavyDinosaurEntity dino;

        HeavyMoveControl(HeavyDinosaurEntity dino) {
            super(dino);
            this.dino = dino;
        }

        @Override
        public void tick() {
            float before = dino.getYRot();
            super.tick();
            float limit = dino.turnLimit();
            dino.setYRot(before + Mth.clamp(Mth.wrapDegrees(dino.getYRot() - before), -limit, limit));
        }
    }
}
