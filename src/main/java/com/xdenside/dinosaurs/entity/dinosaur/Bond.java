package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.config.DinoConfig;
import com.xdenside.dinosaurs.journal.FieldJournal;
import com.xdenside.dinosaurs.journal.Note;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * What one animal thinks of the players: how much it trusts them, whether it has joined them, and how far a hatchling
 * has grown. Tame animals belong to everyone in the world. Lives on the server; trust, tame and order are synced by the
 * animal itself. A species can be befriended when it has an item tag named {@code <species>_food}.
 */
public final class Bond {
    public enum Order { FOLLOW, STAY, WANDER }

    public static final float FULL = 100;
    /** From here on a wild animal no longer minds a player close by. */
    public static final float AT_EASE = 30;
    private static final int WILD_MEAL_GAP = 600;
    private static final int RAISED_MEAL_GAP = 900;
    private static final int HUNGRY_AFTER = 5000;
    /** How often they help themselves from a trough: a young one, a grown one, one that is hurt. */
    private static final int TROUGH_GAP_YOUNG = 2400;
    private static final int TROUGH_GAP = 4000;
    private static final int TROUGH_GAP_HURT = 600;

    private final CompanionEntity dino;
    private float grown = 1;
    private long fedAt = Long.MIN_VALUE / 2;
    private long loveUntil;
    private long nextEgg;
    private @Nullable UUID friend;

    Bond(CompanionEntity dino) {
        this.dino = dino;
    }

    /** Small animals hatch relatively bigger, or nobody would find them in the grass. */
    private float hatchScale() {
        return dino.species().height() < 2 ? 0.34F : 0.2F;
    }

    public static TagKey<Item> food(DinosaurSpecies species) {
        return TagKey.create(Registries.ITEM, DinosaursMod.id(species.id() + "_food"));
    }

    public boolean likes(ItemStack stack) {
        return stack.is(food(dino.species()));
    }

    public boolean adult() {
        return dino.isTame() ? dino.getScale() > 0.97F * dino.adultSize() : !dino.young();
    }

    public boolean hungry() {
        return dino.isTame() && dino.level().getGameTime() - fedAt > HUNGRY_AFTER;
    }

    /** Tied at a hitching post: the time since its last meal stands still. */
    public void holdHunger(int ticks) {
        fedAt = Math.min(fedAt + ticks, dino.level().getGameTime());
    }

    /** Ticks since its last meal. */
    public long sinceFed() {
        return dino.level().getGameTime() - fedAt;
    }

    /** For tests: ready for the next meal. */
    public void starve() {
        fedAt = Long.MIN_VALUE / 2;
    }

    public float grown() {
        return grown;
    }

    /** The player it walks after. */
    public @Nullable Player friend() {
        return friend == null ? null : dino.level().getPlayerByUUID(friend);
    }

    /** A hatchling takes whoever is close for its family. */
    public void hatch(@Nullable Player nearest) {
        grown = 0;
        fedAt = dino.level().getGameTime();
        applySize();
        dino.setHealth(dino.getMaxHealth());
        dino.setTrust(20);
        if (nearest != null) {
            join(nearest);
        }
    }

    /** It becomes the players' animal and follows this one. */
    public void join(Player player) {
        dino.setTame(true);
        dino.setOrder(Order.FOLLOW);
        dino.setPersistenceRequired();
        dino.setTarget(null);
        dino.clearHome();
        friend = player.getUUID();
        FieldJournal.note(player, dino.species(), Note.FRIEND);
        if (grown >= 1 && !dino.young()) {
            FieldJournal.note(player, dino.species(), Note.GROWN);
        }
        if (dino.young() && grown >= 1) {       // a wild calf grows up once it has a family
            grown = Mth.clamp((dino.getScale() - hatchScale()) / (1 - hatchScale()), 0, 0.99F);
        }
    }

    /** Somebody whistled: it follows whoever did, or stays where it is. */
    public void hear(Player player, Order order) {
        dino.setOrder(order);
        friend = player.getUUID();
        dino.setTarget(null);
    }

    /** @return whether it ate */
    public boolean feed(Player player, ItemStack stack) {
        ServerLevel level = (ServerLevel) dino.level();
        long now = level.getGameTime();
        boolean hurt = dino.getHealth() < dino.getMaxHealth();
        boolean ready = now - fedAt > (dino.isTame() ? RAISED_MEAL_GAP : WILD_MEAL_GAP);
        if (!ready && !hurt) {
            tell(player, "full", ChatFormatting.GRAY);
            return false;
        }
        chew(level, stack);
        stack.consume(1, player);
        dino.heal(dino.getMaxHealth() * 0.08F);
        if (ready && dino.isTame() && adult() && dino.species().behaviorClass() != BehaviorClass.SWIMMER && now > nextEgg) {
            loveUntil = now + 600;      // ready to pair with another fed, grown, tame one of its kind for half a minute
            burst(level, ParticleTypes.HEART, dino.getX(), dino.getY() + dino.getBbHeight(), dino.getZ(), 8, dino.getBbWidth() * 0.5);
        }
        if (ready) {
            fedAt = now;
            dino.setTrust(dino.trust() + (dino.isTame() ? 8 : dino.mealTrust()));
            if (grown < 1) {
                grow(0.05F);
            }
            hearts(level, 5);
        }
        if (!dino.isTame() && dino.trust() >= FULL && !dino.isAlpha()) {
            join(player);
            hearts(level, 14);
            dino.playAmbientSound();
            tell(player, "joined", ChatFormatting.GREEN);
        } else {
            status(player);
        }
        return true;
    }

    /** Whether it would walk to a trough now. */
    public boolean peckish() {
        long since = dino.level().getGameTime() - fedAt;
        return dino.isTame() && (since > (grown < 1 ? TROUGH_GAP_YOUNG : TROUGH_GAP) || since > TROUGH_GAP_HURT && dino.getHealth() < dino.getMaxHealth() * 0.7F);
    }

    /** It helped itself. That fills it and helps it grow, but means less to it than food from a hand. */
    public void eat(ItemStack stack) {
        ServerLevel level = (ServerLevel) dino.level();
        chew(level, stack);
        fedAt = level.getGameTime();
        dino.heal(dino.getMaxHealth() * 0.08F);
        dino.setTrust(dino.trust() + 2);
        if (grown < 1) {
            grow(0.04F);
        }
    }

    /** A night beside its people. */
    public void rest() {
        dino.heal(dino.getMaxHealth() * 0.5F);
        dino.setTrust(dino.trust() + 3);
        hearts((ServerLevel) dino.level(), 4);
    }

    /** Hurting it costs trust; a wild one forgets you at once. */
    void hurtBy(Player player) {
        dino.setTrust(dino.isTame() ? dino.trust() - 4 : 0);
    }

    public void nextOrder(Player player) {
        Order next = Order.values()[(dino.order().ordinal() + 1) % Order.values().length];
        dino.setOrder(next);
        dino.getNavigation().stop();
        dino.setTarget(null);
        friend = player.getUUID();
        if (next == Order.WANDER) {
            dino.setHomeTo(dino.blockPosition(), 18);
        } else {
            dino.clearHome();
        }
        player.sendOverlayMessage(Component.translatable("bond.dinosaurs.order." + next.name().toLowerCase(java.util.Locale.ROOT), dino.getDisplayName()).withStyle(ChatFormatting.YELLOW));
    }

    public void pet(Player player) {
        hearts((ServerLevel) dino.level(), 2);
        status(player);
    }

    public void status(Player player) {
        int trust = Math.round(dino.trust());
        Component state = Component.translatable(hungry() ? "bond.dinosaurs.hungry" : "bond.dinosaurs.content");
        Component line = dino.isTame() && grown < 1
                ? Component.translatable("bond.dinosaurs.young", dino.getDisplayName(), trust, Math.round(grown * 100), state)
                : dino.isTame() ? Component.translatable("bond.dinosaurs.tame", dino.getDisplayName(), trust, state)
                : Component.translatable("bond.dinosaurs.wild", dino.getDisplayName(), trust);
        if (dino.coat() != Coat.USUAL) {
            line = line.copy().append(" · ").append(Component.translatable(dino.coat().key()));
        }
        player.sendOverlayMessage(line);
    }

    public void tell(Player player, String key, ChatFormatting colour) {
        player.sendOverlayMessage(Component.translatable("bond.dinosaurs." + key, dino.getDisplayName()).withStyle(colour));
    }

    public boolean inLove() {
        return loveUntil > dino.level().getGameTime();
    }

    /** Two fed, grown, tame ones of a kind close together: they pair, and one lays an egg on the ground beside it. */
    private void pair(ServerLevel level) {
        CompanionEntity mate = level.getEntitiesOfClass(CompanionEntity.class, dino.getBoundingBox().inflate(10 + dino.getBbWidth()),
                other -> other != dino && other.species() == dino.species() && other.isTame() && other.bond().inLove()).stream().findFirst().orElse(null);
        if (mate == null) {
            return;
        }
        long now = level.getGameTime();
        loveUntil = mate.bond().loveUntil = 0;
        nextEgg = mate.bond().nextEgg = now + 20L * 60 * 8;
        hearts(level, 14);
        mate.bond().hearts(level, 14);
        BlockPos at = com.xdenside.dinosaurs.nest.EggBlockEntity.lay(level, dino.blockPosition(), dino.getBbWidth(), dino.species(), dino.coat(), mate.coat());
        Player owner = friend() != null ? friend() : mate.bond().friend();
        if (at != null && owner != null) {
            tell(owner, "laid", ChatFormatting.GREEN);
        }
    }

    /** Once a second. */
    void tick() {
        if (inLove() && dino.level() instanceof ServerLevel level) {
            pair(level);
        }
        if (grown < 1) {
            grow((float) (1 / (DinoConfig.GROW_MINUTES.get() * 60)) * (hungry() ? 0.4F : 1) / (dino instanceof ApexPredatorEntity hunter ? hunter.style.growth() : 1));
        }
        if (dino.isTame() && !hungry() && dino.getHealth() < dino.getMaxHealth() && dino.tickCount - dino.getLastHurtByMobTimestamp() > 200) {
            dino.heal(dino.getMaxHealth() * 0.01F);      // wounds close by themselves, slowly
        }
    }

    public void grow(float amount) {
        boolean small = dino.young();
        grown = Math.min(1, grown + amount);
        float before = dino.getMaxHealth();
        applySize();
        dino.heal(dino.getMaxHealth() - before);
        if (grown >= 1 || small && !dino.young()) {
            hearts((ServerLevel) dino.level(), 10);
        }
        if (grown >= 1 && friend() != null) {
            FieldJournal.note(friend(), dino.species(), Note.GROWN);
            tell(friend(), "grown", ChatFormatting.GREEN);
        }
    }

    /** Size and strength follow its age. One that was raised with trust ends up stronger than any wild animal. */
    private void applySize() {
        float size = Mth.lerp(grown, hatchScale(), 1);      // next to its own adult size
        float care = grown >= 1 ? 1 + 0.25F * dino.trust() / FULL : 1;
        dino.getAttribute(Attributes.SCALE).setBaseValue(Mth.lerp(grown, hatchScale(), dino.adultSize()));
        dino.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(12, dino.species().maxHealth() * (dino.species().height() < 2 ? 1.6F : 1) * size * size * care));
        dino.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(dino.species().attackDamage() * (dino.species().height() < 2 ? 1.5 : 1) * care);
        dino.getAttribute(Attributes.STEP_HEIGHT).setBaseValue(Mth.lerp(grown, 1.1F, dino.adultStep()));
        if (dino.getHealth() > dino.getMaxHealth()) {
            dino.setHealth(dino.getMaxHealth());
        }
    }

    void hearts(ServerLevel level, int count) {
        burst(level, ParticleTypes.HEART, dino.getX(), dino.getY() + dino.getBbHeight() * 0.9, dino.getZ(), count, dino.getBbWidth() * 0.45);
    }

    private void chew(ServerLevel level, ItemStack stack) {
        var mouth = dino.position().add(net.minecraft.world.phys.Vec3.directionFromRotation(0, dino.yBodyRot).scale(Math.min(dino.mouth(), dino.species().width() * 0.5 + 1.8) * 0.85 * dino.getScale()));
        burst(level, new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(stack)), mouth.x, dino.getY() + Math.min(2, dino.getBbHeight() * 0.55), mouth.z, 9, 0.15);
        dino.playSound(com.xdenside.dinosaurs.registry.ModSounds.TRICERATOPS_EAT.get(), 0.7F, dino.getVoicePitch());
    }

    private static void burst(ServerLevel level, ParticleOptions particle, double x, double y, double z, int count, double spread) {
        level.sendParticles(particle, x, y, z, count, spread, spread * 0.6, spread, 0.04);
    }

    void save(ValueOutput output) {
        output.putFloat("Trust", dino.trust());
        output.putBoolean("Tame", dino.isTame());
        output.putBoolean("Saddled", dino.isSaddled());
        output.putInt("Cloth", dino.cloth());
        output.putInt("Order", dino.order().ordinal());
        output.putFloat("Grown", grown);
        output.putLong("FedAt", fedAt);
        output.putLong("NextEgg", nextEgg);
        output.storeNullable("Friend", UUIDUtil.CODEC, friend);
    }

    void load(ValueInput input) {
        dino.setTrust(input.getFloatOr("Trust", 0));
        dino.setTame(input.getBooleanOr("Tame", false));
        dino.setSaddled(input.getBooleanOr("Saddled", false));
        dino.setCloth(input.getIntOr("Cloth", CompanionEntity.UNDYED));
        dino.setOrder(Order.values()[Mth.clamp(input.getIntOr("Order", 0), 0, Order.values().length - 1)]);
        grown = input.getFloatOr("Grown", 1);
        fedAt = input.getLongOr("FedAt", Long.MIN_VALUE / 2);
        nextEgg = input.getLongOr("NextEgg", 0);
        friend = input.read("Friend", UUIDUtil.CODEC).orElse(null);
    }
}
