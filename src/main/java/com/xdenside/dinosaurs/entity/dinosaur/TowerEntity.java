package com.xdenside.dinosaurs.entity.dinosaur;

import com.xdenside.dinosaurs.nest.NestBlock;
import com.xdenside.dinosaurs.registry.ModBlocks;
import com.xdenside.dinosaurs.world.Bearing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

/**
 * The Brachiosaurus as a walking lookout: two sit side by side on a deck above its back, with a big chest behind them.
 * From up there the attack key looks for nests and marks them with smoke; the jump key makes it rear up and stamp.
 */
public class TowerEntity extends MountEntity {
    private static final double SIGHT = 240;
    private static final int LOOK_REST = 200;
    private static final int SMOKE = 240;

    private final SimpleContainer cargo = new SimpleContainer(54) {
        @Override
        public boolean stillValid(Player player) {
            return isAlive() && isSaddled() && player.distanceTo(TowerEntity.this) < 14;
        }
    };
    private List<BlockPos> marked = List.of();
    private int smokeUntil;
    private int nextLook;

    public TowerEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean rooted() {
        return super.rooted() || action() == Action.STOMP;
    }

    /** Degrees its back is tipped up while it rears; BrachiosaurusModel moves the same way. */
    private double rearing() {
        int t = action() == Action.STOMP ? actionTicks() : 0;
        double f = t < 8 || t > 34 ? 0 : t < 25 ? (t - 8) / 17.0 : t < 29 ? 1 : (34 - t) / 5.0;
        return 26 * f * f * (3 - 2 * f);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat = Mth.clamp(getPassengers().indexOf(passenger), 0, 1);
        double bob = Math.sin(gait * Mth.TWO_PI * 2) * style.sway() * stride;
        double angle = rearing() * Mth.DEG_TO_RAD;
        double joint = 82 / 16.0;                           // the body turns round this height
        double up = style.high() - joint;
        double ahead = style.seats()[seat];
        double lift = 26 / 16.0;
        Vec3 at = new Vec3(seat == 0 ? 0.52 : -0.52,
                joint + bob + lift * Math.sin(angle) + up * Math.cos(angle) + ahead * Math.sin(angle),
                ahead * Math.cos(angle) - up * Math.sin(angle) - lift * (1 - Math.cos(angle)));
        return at.scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    // --- looking out ------------------------------------------------------------------------------------------------

    @Override
    public void rideAttack() {
        if (tickCount >= nextLook && level() instanceof ServerLevel level) {
            nextLook = tickCount + LOOK_REST;
            playAmbientSound();
            lookOut(level);
        }
    }

    /** @return the nests with eggs in them that it found, nearest first */
    public List<BlockPos> lookOut(ServerLevel level) {
        Set<BlockPos> nests = new LinkedHashSet<>();
        for (CompanionEntity other : level.getEntitiesOfClass(CompanionEntity.class, getBoundingBox().inflate(SIGHT, 120, SIGHT), other -> other.hasHome() && !other.isTame())) {
            BlockPos home = other.getHomePosition();
            if (!nests.contains(home) && level.hasChunkAt(home)) {
                BlockState state = level.getBlockState(home);
                if (state.getBlock() instanceof NestBlock && state.getValue(NestBlock.EGGS) > 0) {
                    nests.add(home);
                }
            }
        }
        marked = new ArrayList<>(nests);
        marked.sort(Comparator.comparingDouble(nest -> nest.distToCenterSqr(position())));
        smokeUntil = tickCount + SMOKE;
        for (BlockPos nest : marked) {
            for (int high = 0; high < 22; high += 2) {
                smoke(level, nest, high);
            }
        }
        MutableComponent found = Component.empty();
        marked.stream().limit(2).forEach(nest -> found.append(found.getSiblings().isEmpty() ? "" : ", ").append(Component.translatable("bond.dinosaurs.lookout.one",
                level.getBlockState(nest).getBlock().getName(), Math.round(Math.sqrt(nest.distToCenterSqr(position()))), Bearing.way(getX(), getZ(), nest))));
        Component news = marked.isEmpty() ? Component.translatable("bond.dinosaurs.lookout.none").withStyle(ChatFormatting.GRAY)
                : Component.translatable("bond.dinosaurs.lookout", found).withStyle(ChatFormatting.GOLD);
        for (Entity passenger : getPassengers()) {
            if (passenger instanceof Player player) {
                player.sendOverlayMessage(news);
            }
        }
        return marked;
    }

    private static void smoke(ServerLevel level, BlockPos nest, double high) {
        var random = level.getRandom();
        level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, nest.getX() + 0.5 + (random.nextDouble() - 0.5) * 0.5, nest.getY() + 1 + high,
                nest.getZ() + 0.5 + (random.nextDouble() - 0.5) * 0.5, 0, 0, 1, 0, 0.07);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level() instanceof ServerLevel level && tickCount < smokeUntil && tickCount % 5 == 0) {
            marked.stream().filter(level::hasChunkAt).forEach(nest -> smoke(level, nest, 0));
        }
    }

    // --- cargo ------------------------------------------------------------------------------------------------------

    /** The deck chest is part of its saddle. */
    @Override
    public boolean hasCustomInventory() {
        return isSaddled();
    }

    @Override
    public void openCustomInventoryScreen(Player player) {
        if (!level().isClientSide() && isSaddled() && hasPassenger(player)) {
            player.openMenu(new SimpleMenuProvider((id, inventory, who) -> ChestMenu.sixRows(id, inventory, cargo), getDisplayName()));
        }
    }

    public SimpleContainer cargo() {
        return cargo;
    }

    @Override
    protected void unsaddle(ServerLevel level) {
        super.unsaddle(level);
        Containers.dropContents(level, this, cargo);
        cargo.clearContent();
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        ContainerHelper.saveAllItems(output, cargo.getItems());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        cargo.clearContent();
        ContainerHelper.loadAllItems(input, cargo.getItems());
    }
}
