package com.xdenside.dinosaurs.race;

import com.mojang.serialization.Codec;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.Nullable;

/**
 * A tall post with a chequered flag. Click it with an empty hand and everyone close by is counted in: three, two, one, go.
 * Ride the flags round it in order and come back here; it remembers each rider's best time. Sneak and click to read them.
 * Click it again during a race to call yours off.
 */
public class StartPostBlock extends BaseEntityBlock {
    private static final VoxelShape SHAPE = Block.column(5, 0, 16);
    private static final VoxelShape COLLISION = Block.column(5, 0, 24);

    public StartPostBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return COLLISION;
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level instanceof ServerLevel server) || !(player instanceof ServerPlayer racer)) {
            return InteractionResult.SUCCESS;
        }
        if (player.isShiftKeyDown()) {
            if (level.getBlockEntity(pos) instanceof Post post) {
                player.sendSystemMessage(post.board(RaceFlags.of(server).course(server, pos).size()));
            }
            return InteractionResult.SUCCESS;
        }
        Racing.startOrStop(server, pos, racer);
        return InteractionResult.SUCCESS;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Post(pos, state);
    }

    /** The best time of each rider, in ticks. */
    public static class Post extends BlockEntity {
        private static final Codec<Map<String, Integer>> TIMES = Codec.unboundedMap(Codec.STRING, Codec.INT);
        private final Map<String, Integer> best = new LinkedHashMap<>();

        public Post(BlockPos pos, BlockState state) {
            super(Races.START_POST_ENTITY.get(), pos, state);
        }

        /** Notes a finish; true when it beat that rider's best. */
        public boolean finish(String who, int ticks) {
            Integer before = best.get(who);
            if (before == null || ticks < before) {
                best.put(who, ticks);
                setChanged();
                return true;
            }
            return false;
        }

        public Map<String, Integer> best() {
            return Map.copyOf(best);
        }

        Component board(int flags) {
            if (best.isEmpty()) {
                return Component.translatable("race.dinosaurs.board.empty", flags).withStyle(ChatFormatting.GRAY);
            }
            var text = Component.translatable("race.dinosaurs.board", flags).withStyle(ChatFormatting.GOLD);
            best.entrySet().stream().sorted(Map.Entry.comparingByValue(Comparator.naturalOrder())).forEach(entry ->
                    text.append(Component.literal("\n  " + entry.getKey() + "  " + Racing.clock(entry.getValue())).withStyle(ChatFormatting.WHITE)));
            return text;
        }

        @Override
        protected void saveAdditional(ValueOutput output) {
            super.saveAdditional(output);
            output.store("Best", TIMES, Map.copyOf(best));
        }

        @Override
        protected void loadAdditional(ValueInput input) {
            super.loadAdditional(input);
            best.clear();
            input.read("Best", TIMES).ifPresent(best::putAll);
        }
    }
}
