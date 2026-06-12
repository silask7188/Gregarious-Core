package com.gregarious.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

import java.util.function.Supplier;

public abstract class SpreadingBlock extends Block {
    public static final IntegerProperty DISTANCE = IntegerProperty.create("distance", 0, 15);
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    protected final Supplier<Integer> maxDistance;

    public SpreadingBlock(Properties properties, Supplier<Integer> maxDistance) {
        super(properties);
        this.maxDistance = maxDistance;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(DISTANCE, maxDistance.get())
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DISTANCE, ACTIVE);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(DISTANCE) < maxDistance.get();
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        int i = getDistance(neighborState) + 1;
        boolean neighborActive = getActiveState(neighborState);

        if (i == 1 || state.getValue(DISTANCE) != i || state.getValue(ACTIVE) != neighborActive) {
            level.scheduleTick(pos, this, 1);
        }
        return state;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        BlockState newState = updateNetworkState(state, level, pos);
        if (newState != state) {
            level.setBlock(pos, newState, 3);
            // The '3' flag (Block.UPDATE_CLIENTS | Block.UPDATE_NEIGHBORS)
            // ALREADY tells the client to redraw. You don't need the extra helper.
        }
    }

    // 5. Renamed to reflect that it updates the whole network state
    protected BlockState updateNetworkState(BlockState state, LevelAccessor level, BlockPos pos) {
        int minDistance = maxDistance.get();
        boolean isNowActive = false;

        for (Direction direction : Direction.values()) {
            BlockState neighborState = level.getBlockState(pos.relative(direction));

            int neighborDistance = getDistance(neighborState);
            minDistance = Math.min(minDistance, neighborDistance + 1);

            if (neighborDistance < maxDistance.get()) {
                if (getActiveState(neighborState)) {
                    isNowActive = true;
                }
            }
        }

        return state.setValue(DISTANCE, minDistance).setValue(ACTIVE, isNowActive);
    }

    private int getDistance(BlockState state) {
        if (state.getBlock() instanceof ColonyBlock) {
            return 0;
        } else if (state.hasProperty(DISTANCE)) {
            return state.getValue(DISTANCE);
        }
        return maxDistance.get();
    }

    private boolean getActiveState(BlockState state) {
        if (state.getBlock() instanceof ColonyBlock) {
            return state.hasProperty(ColonyBlock.ACTIVE) && state.getValue(ColonyBlock.ACTIVE);
        } else if (state.hasProperty(ACTIVE)) {
            return state.getValue(ACTIVE);
        }
        return false;
    }
}