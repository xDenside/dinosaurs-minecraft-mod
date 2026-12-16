package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.nest.EggBlock;
import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Troodon: a small feathered hunter with very big eyes, out only at night. A wild pack sleeps through the day; after
 * dark they creep up on people, give a nip and dart off, and steal: food or an egg from a nest, or one stack of food from a
 * chest nobody is standing by. Light scares them off, and whatever one carries it drops when hit; it never breaks a block.
 * Won with meat, a tame one follows its friend at night, shows what lurks in the dark, and takes back what wild ones stole.
 */
public class TroodonEntity extends CompsognathusEntity {
    /** Block light at or above this and they will not stay. */
    public static final int TOO_BRIGHT = 10;
    /** A player held light: a torch or lantern in hand this close scares them off. */
    public static final double HELD_LIGHT = 8;
    /** No chest within this many blocks of a player is touched. */
    public static final double GUARDED = 6;
    private static final EntityDataAccessor<Boolean> NAPPING = SynchedEntityData.defineId(TroodonEntity.class, EntityDataSerializers.BOOLEAN);

    private int nextRaid;
    private int nextNip;
    private int awakeUntil;
    private int nextLook;

    public TroodonEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        xpReward = 3;
        nextRaid = 200 + random.nextInt(600);
        nextNip = 100 + random.nextInt(400);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(NAPPING, false);
    }

    /** Curled up asleep, as wild ones are by day. */
    public boolean napping() {
        return entityData.get(NAPPING);
    }

    public void setNapping(boolean napping) {
        entityData.set(NAPPING, napping);
    }

    /** Out and about: night, or woken by something. */
    public boolean awake() {
        return isTame() || !level().isBrightOutside() || tickCount < awakeUntil;
    }

    @Override
    public float mealTrust() {
        return 20;      // five meals
    }

    /** Bold at night, shy by day. */
    @Override
    public double frightRange(Player player) {
        return awake() ? 0 : super.frightRange(player);
    }

    // --- light ------------------------------------------------------------------------------------------------------

    /** Lit up enough that it will not stay there. */
    public static boolean lit(Level level, BlockPos pos) {
        return level.getBrightness(LightLayer.BLOCK, pos) >= TOO_BRIGHT;
    }

    public static boolean holdsLight(Player player) {
        for (ItemStack held : new ItemStack[] {player.getMainHandItem(), player.getOffhandItem()}) {
            if (held.is(Items.TORCH) || held.is(Items.SOUL_TORCH) || held.is(Items.LANTERN) || held.is(Items.SOUL_LANTERN) || held.is(Items.COPPER_TORCH)) {
                return true;
            }
        }
        return false;
    }

    /** What it runs from right now: the light where it stands, or a torch in somebody's hand. Null when it is dark enough. Wild ones only. */
    public @Nullable Vec3 scaredOf() {
        if (isTame()) {
            return null;
        }
        if (lit(level(), blockPosition()) || lit(level(), blockPosition().above())) {
            return brightest();
        }
        for (Player player : level().players()) {
            if (!player.isSpectator() && holdsLight(player) && player.distanceTo(this) < HELD_LIGHT) {
                return player.position();
            }
        }
        return null;
    }

    /** The brightest spot near it, to run away from. */
    private Vec3 brightest() {
        BlockPos at = blockPosition();
        BlockPos best = at;
        int most = -1;
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-4, -1, -4), at.offset(4, 2, 4))) {
            int light = level().getBrightness(LightLayer.BLOCK, pos);
            if (light > most) {
                most = light;
                best = pos.immutable();
            }
        }
        return Vec3.atCenterOf(best);
    }

    // --- nips --------------------------------------------------------------------------------------------------------

    public boolean readyToNip() {
        return !isTame() && !young() && awake() && tickCount >= nextNip && carried().isEmpty();
    }

    public void nipped() {
        nextNip = tickCount + 300 + random.nextInt(500);
    }

    /** A quick snap at an ankle: it barely hurts. */
    public void nip(ServerLevel level, LivingEntity target) {
        startAction(Action.BITE);
        playSound(SoundEvents.FOX_BITE, 0.5F, 1.4F + random.nextFloat() * 0.2F);
        target.hurtServer(level, damageSources().mobAttack(this), 2);
        nipped();
    }

    // --- theft -------------------------------------------------------------------------------------------------------

    public boolean readyToRaid() {
        return !isTame() && !young() && awake() && tickCount >= nextRaid && carried().isEmpty() && alarm() == null;
    }

    public void raided() {
        nextRaid = tickCount + 1200 + random.nextInt(1200);
    }

    /** A chest or barrel with food in it, from no dungeon, and no player within {@link #GUARDED} blocks. */
    public boolean mayRaidChest(BlockPos pos) {
        BlockEntity found = level().getBlockEntity(pos);
        if (!(found instanceof ChestBlockEntity || found instanceof BarrelBlockEntity) || ((RandomizableContainerBlockEntity) found).getLootTable() != null) {
            return false;
        }
        if (guarded(level().players(), pos) || lit(level(), pos.above())) {
            return false;
        }
        var box = (RandomizableContainerBlockEntity) found;
        for (int i = 0; i < box.getContainerSize(); i++) {
            if (food(box.getItem(i))) {
                return true;
            }
        }
        return false;
    }

    /** Somebody stands close enough to see it. */
    public static boolean guarded(List<? extends Player> players, BlockPos pos) {
        Vec3 at = Vec3.atCenterOf(pos);
        return players.stream().anyMatch(player -> !player.isSpectator() && player.position().distanceTo(at) < GUARDED);
    }

    /** A nest with eggs that is not its own kind's, or a single egg on the ground; never in the light. */
    public boolean mayRaidNest(BlockPos pos) {
        BlockState state = level().getBlockState(pos);
        if (lit(level(), pos.above())) {
            return false;
        }
        if (state.getBlock() instanceof NestBlock nest) {
            return state.getValue(NestBlock.EGGS) > 0 && nest.species() != species();
        }
        return state.getBlock() instanceof EggBlock egg && egg.species() != species();
    }

    /**
     * Takes one stack of food out of the chest, at most one stack each raid, and carries it off.
     * @return whether it took anything
     */
    public boolean raidChest(BlockPos pos) {
        if (!carried().isEmpty() || !mayRaidChest(pos) || !(level() instanceof ServerLevel level)) {
            return false;
        }
        var box = (RandomizableContainerBlockEntity) level.getBlockEntity(pos);
        for (int i = 0; i < box.getContainerSize(); i++) {
            ItemStack stack = box.getItem(i);
            if (food(stack)) {
                hold(box.removeItemNoUpdate(i), Integer.MAX_VALUE / 2);
                box.setChanged();
                level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.4F, 1.6F);
                raided();
                return true;
            }
        }
        return false;
    }

    /** Takes one egg from a nest, or the egg lying there. */
    public boolean raidNest(BlockPos pos) {
        if (!carried().isEmpty() || !mayRaidNest(pos) || !(level() instanceof ServerLevel level)) {
            return false;
        }
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof NestBlock nest) {
            level.setBlockAndUpdate(pos, state.setValue(NestBlock.EGGS, state.getValue(NestBlock.EGGS) - 1));
            hold(new ItemStack(ModBlocks.EGGS.get(nest.species()).get()), Integer.MAX_VALUE / 2);
        } else {
            List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(state, level, pos, level.getBlockEntity(pos));
            level.removeBlock(pos, false);
            hold(drops.isEmpty() ? new ItemStack(state.getBlock()) : drops.getFirst(), Integer.MAX_VALUE / 2);
        }
        level.playSound(null, pos, SoundEvents.SNIFFER_EGG_PLOP, SoundSource.BLOCKS, 0.5F, 1.3F);
        raided();
        return true;
    }

    /** What it stole it keeps; only scraps picked up off the ground are eaten. */
    @Override
    protected boolean eats(ItemStack held) {
        return held.getCount() == 1 && held.has(net.minecraft.core.component.DataComponents.FOOD);
    }

    /** Leaves its loot where it lies down at dawn, for anyone who follows the tracks; it does not rot away there. */
    public void cache() {
        if (level() instanceof ServerLevel level && !carried().isEmpty()) {
            ItemEntity left = spawnAtLocation(level, carried().copy());
            if (left != null) {
                left.setUnlimitedLifetime();
            }
            setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    /** A tame one takes back what a wild one carries. */
    public void takeFrom(TroodonEntity thief) {
        if (carried().isEmpty() && !thief.carried().isEmpty()) {
            hold(thief.carried().copy(), Integer.MAX_VALUE / 2);
            thief.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            thief.startAction(Action.WARN);
            playSound(SoundEvents.ITEM_PICKUP, 0.4F, 1.5F);
        }
    }

    // --- life --------------------------------------------------------------------------------------------------------

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        boolean hurt = super.hurtServer(level, source, damage);
        if (hurt) {
            awakeUntil = tickCount + 400;
            setNapping(false);
            if (!carried().isEmpty()) {
                dropCarried();
            }
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!(level() instanceof ServerLevel level) || !isAlive()) {
            return;
        }
        if (tickCount % 20 == 3) {
            boolean sleepy = !isTame() && !awake() && getTarget() == null && alarm() == null && scaredOf() == null;
            if (sleepy && !napping()) {
                cache();
                getNavigation().stop();
            }
            setNapping(sleepy);
        }
        if (isTame() && !level.isBrightOutside() && tickCount >= nextLook && bond().friend() != null && distanceTo(bond().friend()) < 24) {
            nextLook = tickCount + 100;
            // Eyes made for the dark: whatever lurks close by shows itself to its friend.
            for (LivingEntity lurker : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(20, 8, 20), e -> e instanceof Enemy && e.isAlive())) {
                lurker.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false));
            }
        }
    }

    @Override
    public boolean isPushable() {
        return !napping() && super.isPushable();
    }

    @Override
    protected boolean shovedBy(Entity entity) {
        return true;
    }

    @Override
    protected net.minecraft.sounds.@Nullable SoundEvent getAmbientSound() {
        return napping() ? null : super.getAmbientSound();
    }

    @Override
    public float getVoicePitch() {
        return (young() ? 1.6F : 1.25F) + random.nextFloat() * 0.12F;
    }

    @Override
    protected void addAdditionalSaveData(net.minecraft.world.level.storage.ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Napping", napping());
    }

    @Override
    protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
        super.readAdditionalSaveData(input);
        setNapping(input.getBooleanOr("Napping", false));
    }

    /** A wide look round for a nest, an egg or a chest to rob: returns where it is, or null. */
    public @Nullable BlockPos findLoot(int reach) {
        BlockPos at = blockPosition();
        BlockPos best = null;
        if (level() instanceof ServerLevel level) {
            for (BlockEntity entity : nearbyBlockEntities(level, at, reach)) {
                if (mayRaidChest(entity.getBlockPos()) && (best == null || entity.getBlockPos().distSqr(at) < best.distSqr(at))) {
                    best = entity.getBlockPos();
                }
            }
        }
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-reach, -4, -reach), at.offset(reach, 4, reach))) {
            if ((best == null || pos.distSqr(at) < best.distSqr(at)) && mayRaidNest(pos)) {
                best = pos.immutable();
            }
        }
        return best;
    }

    private static List<BlockEntity> nearbyBlockEntities(ServerLevel level, BlockPos at, int reach) {
        List<BlockEntity> found = new java.util.ArrayList<>();
        AABB box = new AABB(at).inflate(reach, 4, reach);
        for (int cx = (at.getX() - reach) >> 4; cx <= (at.getX() + reach) >> 4; cx++) {
            for (int cz = (at.getZ() - reach) >> 4; cz <= (at.getZ() + reach) >> 4; cz++) {
                if (level.hasChunk(cx, cz)) {
                    for (BlockEntity entity : level.getChunk(cx, cz).getBlockEntities().values()) {
                        if (box.contains(Vec3.atCenterOf(entity.getBlockPos()))) {
                            found.add(entity);
                        }
                    }
                }
            }
        }
        return found;
    }
}
