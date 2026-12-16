package com.xdenside.dinosaurs.camera;

import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.FlyerEntity;
import com.xdenside.dinosaurs.journal.FieldJournal;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Hold use to raise it to your eye (the view closes in), let go to take the picture. Each picture uses a sheet of paper
 * and comes out as a photograph of the animal in the middle of the frame, with the day, who took it and what was going on.
 * The first picture of each kind goes into the journal.
 */
public class FieldCameraItem extends Item {
    /** How far the lens reaches. */
    public static final double REACH = 96;

    public FieldCameraItem(Properties properties) {
        super(properties);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 1200;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPYGLASS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        player.playSound(SoundEvents.SPYGLASS_USE, 0.6F, 1.3F);
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        snap(level, entity);
        return stack;
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remainingTime) {
        snap(level, entity);
        return true;
    }

    private static void snap(Level level, LivingEntity entity) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof ServerPlayer player)) {
            return;
        }
        DinosaurEntity subject = subject(player);
        if (subject == null) {
            player.sendOverlayMessage(Component.translatable("camera.dinosaurs.empty").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (!player.getAbilities().instabuild && !takePaper(player)) {
            player.sendOverlayMessage(Component.translatable("camera.dinosaurs.no_paper").withStyle(ChatFormatting.GRAY));
            return;
        }
        server.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SPYGLASS_STOP_USING, SoundSource.PLAYERS, 0.7F, 1.9F);
        ItemStack photo = photograph(server, player, subject);
        if (!player.getInventory().add(photo)) {
            player.spawnAtLocation(server, photo);
        }
        FieldJournal.photo(player, subject.species());
    }

    /** The animal nearest the middle of the frame, in plain sight. */
    public static @Nullable DinosaurEntity subject(Player player) {
        Vec3 eyes = player.getEyePosition();
        Vec3 look = player.getViewVector(1);
        Vec3 far = eyes.add(look.scale(REACH));
        var wall = player.level().clip(new ClipContext(eyes, far, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player));
        Vec3 end = wall.getLocation();
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, eyes, end, player.getBoundingBox().expandTowards(end.subtract(eyes)).inflate(2),
                found -> found instanceof DinosaurEntity && found.isAlive() && found != player.getVehicle(), eyes.distanceToSqr(end));
        if (hit != null && hit.getEntity() instanceof DinosaurEntity dino) {
            return dino;
        }
        // nothing dead centre: the one closest to the middle, a little to the side
        DinosaurEntity best = null;
        double bestAngle = 0.985;
        for (DinosaurEntity dino : player.level().getEntitiesOfClass(DinosaurEntity.class, player.getBoundingBox().inflate(REACH),
                dino -> dino.isAlive() && dino != player.getVehicle())) {
            Vec3 to = dino.getBoundingBox().getCenter().subtract(eyes);
            double angle = to.normalize().dot(look);
            if (angle > bestAngle && to.lengthSqr() < REACH * REACH && player.hasLineOfSight(dino)) {
                best = dino;
                bestAngle = angle;
            }
        }
        return best;
    }

    private static boolean takePaper(Player player) {
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (stack.is(Items.PAPER)) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    /** What makes the picture: kept in grey lines under its name. */
    public static List<String> moments(Entity subject) {
        List<String> out = new ArrayList<>();
        if (subject instanceof CompanionEntity dino) {
            if (dino.isAlpha()) {
                out.add("alpha");
            }
            if (dino.young()) {
                out.add("young");
            }
            if (dino.coat().rare) {
                out.add("rare");
            }
            if (dino instanceof FlyerEntity flyer && flyer.flying()) {
                out.add("flying");
            }
            if (dino.getTarget() != null) {
                out.add("hunting");
            }
        }
        if (subject.isInWater() && !(subject instanceof FlyerEntity)) {
            out.add("water");
        }
        if (subject.level().isThundering()) {
            out.add("storm");
        } else if (subject.level().isDarkOutside()) {
            out.add("night");
        }
        return out;
    }

    public static ItemStack photograph(ServerLevel level, ServerPlayer player, DinosaurEntity subject) {
        ItemStack photo = new ItemStack(Camera.PHOTOGRAPH.get());
        photo.set(DataComponents.CUSTOM_NAME, Component.translatable("item.dinosaurs.photograph.of", subject.getDisplayName()).withStyle(style -> style.withItalic(false)));
        List<Component> lines = new ArrayList<>();
        int day = (int) (level.getOverworldClockTime() / 24000) + 1;
        lines.add(grey(Component.translatable("camera.dinosaurs.taken", day, player.getGameProfile().name())));
        for (String moment : moments(subject)) {
            lines.add(grey(Component.translatable("camera.dinosaurs.moment." + moment)));
        }
        if (subject.getFirstPassenger() instanceof Player rider) {
            lines.add(grey(Component.translatable("camera.dinosaurs.moment.ridden", rider.getGameProfile().name())));
        }
        photo.set(DataComponents.LORE, new ItemLore(lines));
        return photo;
    }

    private static Component grey(Component text) {
        return text.copy().withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
    }
}
