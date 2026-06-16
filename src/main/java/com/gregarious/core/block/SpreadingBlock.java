package com.gregarious.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import com.gregarious.core.blockentity.ColonyBlockEntity;

public abstract class SpreadingBlock extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public SpreadingBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(ACTIVE);
    }

    public static ColonyBlockEntity findParentColonyForBlock(Level level, BlockPos startPos) {
        BlockState startState = level.getBlockState(startPos);
        if (startState.getBlock() instanceof ColonyBlock) {
            BlockEntity be = level.getBlockEntity(startPos);
            if (be instanceof ColonyBlockEntity colonyBE) {
                return colonyBE;
            }
        }
        if (!(startState.getBlock() instanceof SpreadingBlock)) {
            return null;
        }
        Block targetBlock = startState.getBlock();
        
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        java.util.Queue<BlockPos> queue = new java.util.LinkedList<>();
        queue.add(startPos);
        visited.add(startPos);

        while (!queue.isEmpty() && visited.size() < 1000) {
            BlockPos current = queue.poll();
            BlockState state = level.getBlockState(current);
            if (state.getBlock() instanceof ColonyBlock) {
                BlockEntity be = level.getBlockEntity(current);
                if (be instanceof ColonyBlockEntity colonyBE) {
                    return colonyBE;
                }
            }
            if (state.getBlock() == targetBlock || state.getBlock() instanceof ColonyBlock) {
                for (Direction dir : Direction.values()) {
                    BlockPos neighbor = current.relative(dir);
                    if (!visited.contains(neighbor)) {
                        visited.add(neighbor);
                        queue.add(neighbor);
                    }
                }
            }
        }
        return null;
    }

    public static ColonyBlockEntity getTouchingDifferentColony(Level level, BlockPos targetPos, ColonyBlockEntity selfColony) {
        for (Direction dir : Direction.values()) {
            BlockPos neighbor = targetPos.relative(dir);
            if (neighbor.equals(selfColony.getBlockPos())) continue;
            BlockState state = level.getBlockState(neighbor);
            if (state.getBlock() instanceof ColonyBlock) {
                BlockEntity be = level.getBlockEntity(neighbor);
                if (be instanceof ColonyBlockEntity otherColony && otherColony != selfColony) {
                    return otherColony;
                }
            } else if (state.getBlock() instanceof SpreadingBlock) {
                ColonyBlockEntity otherColony = findParentColonyForBlock(level, neighbor);
                if (otherColony != null && otherColony != selfColony) {
                    return otherColony;
                }
            }
        }
        return null;
    }
}