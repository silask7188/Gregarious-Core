package com.gregarious.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.NotNull;

import java.util.function.Supplier;

/**
 * A block in the biological network that can spread to adjacent food blocks
 * if it is within range of an active colony.
 */
public class TunnelBlock extends SpreadingBlock {
    private final Supplier<String> foodBlockId;
    private final Supplier<String> tunnelBlockId;
    private final Supplier<String> nodeBlockId;
    private final Supplier<Float> bloomChance;
    private final Supplier<Integer> regrowTicks;
    public static final BooleanProperty CAN_REGEN = BooleanProperty.create(
            "can_regen");
    public static final BooleanProperty BLOOM = BooleanProperty.create(
            "bloom");

    public TunnelBlock(Properties properties,
                       Supplier<Integer> maxDistance,
                       Supplier<String> foodBlockId,
                       Supplier<String> tunnelBlockId,
                       Supplier<String> nodeBlockId,
                       Supplier<Float> bloomChance,
                       Supplier<Integer> regrowTicks) {
        super(properties, maxDistance);
        this.foodBlockId = foodBlockId;
        this.tunnelBlockId = tunnelBlockId;
        this.nodeBlockId = nodeBlockId;
        this.bloomChance = bloomChance;
        this.regrowTicks = regrowTicks;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(BLOOM, false)
                .setValue(CAN_REGEN, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BLOOM, CAN_REGEN);
    }

    @Override
    public void tick(BlockState state, ServerLevel level,
                     BlockPos pos, RandomSource random) {
        super.tick(state, level, pos, random);
        BlockState newState = level.getBlockState(pos);
        if (newState.getBlock() == this && newState.getValue(DISTANCE) < this.maxDistance.get()) {
            if (random.nextFloat() < 0.2f) {
                attemptSpread(newState, level, pos, random, 0.5f);
            }
        }
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return (state.getValue(CAN_REGEN) && !state.getValue(BLOOM)) ||
                state.getValue(DISTANCE) < this.maxDistance.get();
        // so that it can spread even when theres a bloom on a piece that
        // wants to spread
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        attemptSpread(state, level, pos, random, 0.3f);
        if (state.getValue(CAN_REGEN) && !state.getValue(BLOOM) && random.nextInt(3) == 0) {
            level.setBlockAndUpdate(pos, state.setValue(BLOOM, true));
        }
    }

    @SuppressWarnings("deprecation") // if we ever want to move this to 1.20
    // .1+ we change to useEmptyHand or something
    @Override
    public @NotNull InteractionResult use(BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (state.getValue(BLOOM)) {
            if (!level.isClientSide()) {
                Direction hitFace = hit.getDirection();
                Block.popResourceFromFace(level, pos, hitFace,
                        new ItemStack(net.minecraft.world.item.Items.APPLE));
                level.setBlockAndUpdate(pos, state.setValue(BLOOM, false));
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    private void attemptSpread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, float baseChance) {
        if (!state.getValue(ACTIVE)) return;

        for (Direction direction : Direction.values()) {
            if (random.nextFloat() > baseChance) continue;

            BlockPos targetPos = pos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);

            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(targetState.getBlock());
            if (targetId != null && targetId.toString().equals(foodBlockId.get())) {
                if (ColonyBlock.getModNeighborCount(level, targetPos) <= 1) {
                    String resultId = tunnelBlockId.get();
                    ResourceLocation resRL = new ResourceLocation(resultId);
                    Block resultBlock = ForgeRegistries.BLOCKS.getValue(resRL);
                    if (resultBlock != null && resultBlock != net.minecraft.world.level.block.Blocks.AIR) {
                        float rand = random.nextFloat();
                        level.setBlockAndUpdate(targetPos,
                                resultBlock.defaultBlockState()
                                        .setValue(BLOOM, rand < .25f)
                                        .setValue(CAN_REGEN, rand < .25f));
                    }
                }
            }
        }
    }
}
