package com.gregarious.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.function.Supplier;

/**
 * A junction in the biological network that can spread to adjacent food blocks.
 */
public class NodeBlock extends SpreadingBlock {
    private final Supplier<String> foodBlockId;
    private final Supplier<String> tunnelBlockId;

    public NodeBlock(Properties properties,
                     Supplier<Integer> maxDistance,
                     Supplier<String> foodBlockId,
                     Supplier<String> tunnelBlockId) {
        super(properties, maxDistance);
        this.foodBlockId = foodBlockId;
        this.tunnelBlockId = tunnelBlockId;
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        BlockState newState = level.getBlockState(pos);
        if (newState.getBlock() == this && newState.getValue(DISTANCE) < 7) {
            if (random.nextFloat() < 0.3f) { // Nodes spread more aggressively than tunnels
                attemptSpread(newState, level, pos, random, 0.6f);
            }
        }
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        attemptSpread(state, level, pos, random, 0.4f);
    }

    private void attemptSpread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, float baseChance) {
        if (state.getValue(DISTANCE) >= 7) return;

        for (Direction direction : Direction.values()) {
            if (random.nextFloat() > baseChance) continue;

            BlockPos targetPos = pos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);

            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(targetState.getBlock());
            if (targetId != null && targetId.toString().equals(foodBlockId.get())) {
                // Nodes are denser, allowing up to 3 neighbors for branching
                if (ColonyBlock.getModNeighborCount(level, targetPos) <= 3) {
                    ResourceLocation resRL = new ResourceLocation(tunnelBlockId.get());
                    Block tunnelBlock = ForgeRegistries.BLOCKS.getValue(resRL);
                    if (tunnelBlock != null && tunnelBlock != net.minecraft.world.level.block.Blocks.AIR) {
                        level.setBlockAndUpdate(targetPos, tunnelBlock.defaultBlockState());
                    }
                }
            }
        }
    }
}
