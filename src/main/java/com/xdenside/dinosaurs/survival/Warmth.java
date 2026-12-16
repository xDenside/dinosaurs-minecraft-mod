package com.xdenside.dinosaurs.survival;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.config.DinoConfig;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.nest.EggBlockEntity;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.delta.DeltaTerrain;
import com.xdenside.dinosaurs.world.delta.DeltaWorld;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Heat and cold. Every player has one number: 0 is comfortable, below {@link #NOTICE} they see their breath, above it they
 * sweat, and past {@link #HARD} they get a little slower and hungrier. It never hurts. Most of the land is comfortable by
 * day; the volcano is hot, the highlands and the sky above them are cold, nights are cool and worse when wet.
 */
public final class Warmth {
    public static final float NOTICE = 0.5F;
    public static final float HARD = 1;
    public static final TagKey<Item> WARM_CLOTHES = TagKey.create(Registries.ITEM, DinosaursMod.id("warm_clothes"));
    /** Fur: one coat of it does what a whole set of hide does, and more. */
    public static final TagKey<Item> FUR_CLOTHES = TagKey.create(Registries.ITEM, DinosaursMod.id("fur_clothes"));
    public static final float HIDE_WARMS = 0.24F;
    public static final float FUR_WARMS = 1.05F;
    public static final TagKey<Item> SUN_HATS = TagKey.create(Registries.ITEM, DinosaursMod.id("sun_hats"));

    private static final int EVERY = 10;
    private static final float DRIFT = 0.012F;       // towards trouble: more than half a minute
    private static final float RELIEF = 0.06F;       // back to comfort: a few seconds
    private static final int SAY_AGAIN = 3600;
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Identifier SLOW = DinosaursMod.id("heat_and_cold");

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, DinosaursMod.MOD_ID);
    /** Only the player it belongs to is told. */
    public static final Supplier<AttachmentType<Float>> FEELS = ATTACHMENTS.register("warmth",
            () -> AttachmentType.builder(() -> 0F).sync((holder, to) -> holder == to, ByteBufCodecs.FLOAT).build());

    private static final Map<ServerPlayer, Long> TOLD = new WeakHashMap<>();

    private Warmth() {}

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }

    /** What the place does to somebody there, before clothes, fire and company. */
    public static float climate(DeltaTerrain.Zone zone, double height, boolean night, boolean sky, boolean rain) {
        float warm = switch (zone) {
            case VOLCANO -> 1.25F;
            case JUNGLE -> 0.35F;
            case FLATS -> 0.25F;
            case RIVER, GROVE, VALLEY -> 0.1F;
            case TOWERS -> -0.15F;
            case HIGHLANDS -> -0.6F;
            case LAKE, CONIFER -> -0.35F;
            case PEAKS -> -0.7F;
            case SNOW_WOOD -> -1.0F;
            case SNOWFIELD -> -1.2F;
            case GLACIER -> -1.4F;
            case COAST -> 0.15F;
            case SEA -> -0.1F;
            case SWAMP -> 0.4F;
            case BADLANDS -> 0.95F;
            case CANYON -> 0.75F;
        };
        warm -= (float) Mth.clamp((height - 115) / 90, 0, 1.2) * (zone == DeltaTerrain.Zone.VOLCANO ? 0.4F : 1);
        warm -= night ? 0.55F : 0;
        warm -= rain && sky ? 0.25F : 0;
        return sky ? warm : warm * 0.6F;      // a roof or a tree keeps off both
    }

    /** Where the number is heading for this player. */
    public static float target(ServerPlayer player) {
        ServerLevel level = player.level();
        BlockPos pos = player.blockPosition();
        boolean sky = level.canSeeSky(pos.above());
        float warm = climate(DeltaWorld.terrain(level).sample(pos.getX(), pos.getZ()).zone(), player.getY(), level.isDarkOutside(), sky, level.isRaining());
        if (player.isInWater()) {
            if (hotSpring(level, pos)) {
                return Math.max(0.2F, warm);
            }
            warm -= 0.7F;
        }
        boolean fire = EggBlockEntity.warm(level, pos) || player.hasEffect(com.xdenside.dinosaurs.registry.ModEffects.WARM_BELLY);
        float clothes = clothes(player);
        if (warm < 0) {
            warm = Math.min(0, warm + clothes);
            warm *= company(player);
            return fire ? Math.max(warm, 0.1F) : warm;
        }
        if (sky && player.getItemBySlot(EquipmentSlot.HEAD).is(SUN_HATS)) {
            warm -= 0.45F;
        }
        return Math.max(0, warm) + clothes / 3 + (fire ? 0.2F : 0);
    }

    /** How much of the cold what this player wears keeps off. */
    public static float clothes(net.minecraft.world.entity.LivingEntity player) {
        float warm = 0;
        for (EquipmentSlot slot : WORN) {
            var worn = player.getItemBySlot(slot);
            warm += worn.is(FUR_CLOTHES) ? FUR_WARMS : worn.is(WARM_CLOTHES) ? HIDE_WARMS : 0;
        }
        return warm;
    }

    private static boolean hotSpring(ServerLevel level, BlockPos pos) {
        return BlockPos.betweenClosedStream(pos.offset(-2, -3, -2), pos.offset(2, 0, 2)).anyMatch(at -> level.getBlockState(at).is(ModBlocks.SINTER.get()));
    }

    /** A grown dinosaur is better than a fire, unless you are up in the wind with it. Thick fur is best. Returns how much of the cold is left. */
    private static float company(ServerPlayer player) {
        float left = 1;
        for (CompanionEntity dino : player.level().getEntitiesOfClass(CompanionEntity.class, player.getBoundingBox().inflate(2.5), dino -> dino.isTame() && !dino.young() && dino.grounded())) {
            left = Math.min(left, Species.shaggy(dino.species()) ? 0.15F : 0.4F);
        }
        return left;
    }

    public static float of(net.minecraft.world.entity.player.Player player) {
        return player.getData(FEELS);
    }

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % EVERY != 0) {
            return;
        }
        boolean minds = DinoConfig.TEMPERATURE.get() && player.isAlive() && !player.isCreative() && !player.isSpectator() && DeltaWorld.isPrehistoric(player.level());
        float now = player.getData(FEELS);
        if (!minds) {
            if (now != 0) {
                set(player, 0);
            }
            return;
        }
        feel(player, step(now, target(player)));
    }

    /** One half second. */
    public static float step(float now, float target) {
        boolean relief = Math.abs(target) < Math.abs(now) || target * now < 0;
        float next = now + (target - now) * (relief ? RELIEF : DRIFT);
        return Math.abs(target - next) < 0.02F ? target : next;
    }

    private static void set(ServerPlayer player, float value) {
        if (value != player.getData(FEELS)) {
            player.setData(FEELS, value);
        }
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        boolean hard = Math.abs(value) > HARD;
        if (speed != null && hard != speed.hasModifier(SLOW)) {
            if (hard) {
                speed.addTransientModifier(new AttributeModifier(SLOW, -0.12, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            } else {
                speed.removeModifier(SLOW);
            }
        }
    }

    /** For tests and pictures too. */
    public static void feel(ServerPlayer player, float value) {
        float before = player.getData(FEELS);
        set(player, value);
        if (Math.abs(value) > HARD) {
            player.causeFoodExhaustion(0.03F);
        }
        ServerLevel level = player.level();
        Vec3 ahead = player.getLookAngle();
        if (value < -NOTICE && player.tickCount % 60 < EVERY) {
            level.sendParticles(ParticleTypes.WHITE_SMOKE, player.getX() + ahead.x * 1.3, player.getEyeY() - 0.35 + ahead.y, player.getZ() + ahead.z * 1.3, 2, 0.06, 0.03, 0.06, 0.004);
        } else if (value > NOTICE && player.tickCount % 80 < EVERY) {
            level.sendParticles(ParticleTypes.SPLASH, player.getX(), player.getEyeY() + 0.15, player.getZ(), 2, 0.18, 0.05, 0.18, 0);
        }
        boolean crossed = Math.abs(before) <= NOTICE && Math.abs(value) > NOTICE;
        if (crossed && level.getGameTime() - TOLD.getOrDefault(player, -(long) SAY_AGAIN) >= SAY_AGAIN) {
            TOLD.put(player, level.getGameTime());
            player.sendOverlayMessage(Component.translatable(value < 0 ? "warmth.dinosaurs.cold" : "warmth.dinosaurs.hot").withStyle(value < 0 ? ChatFormatting.AQUA : ChatFormatting.GOLD));
        }
    }
}
