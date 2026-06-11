package com.gregarious.core.block;

import com.gregarious.core.blockentity.ColonyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * The heart of the biological network.
 * Consumes fuel and spreads the network to adjacent food blocks.
 */
public class ColonyBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    
    private final Supplier<String> foodBlockId;
    private final Supplier<String> tunnelBlockId;
    private final Supplier<String> foodId;
    private final Supplier<Integer> foodTicks;

    public ColonyBlock(Properties properties, Supplier<String> foodBlockId,
                       Supplier<String> tunnelBlockId, Supplier<String> foodId,
                       Supplier<Integer> foodTicks) {
        super(properties);
        this.foodBlockId = foodBlockId;
        this.tunnelBlockId = tunnelBlockId;
        this.foodId = foodId;
        this.foodTicks = foodTicks;
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack itemStack = player.getItemInHand(hand);
        ResourceLocation itemRL = ForgeRegistries.ITEMS.getKey(itemStack.getItem());
        
        if (itemRL != null && itemRL.toString().equals(foodId.get()) && !state.getValue(ACTIVE) ) {
            if (!level.isClientSide) {
                BlockEntity be = level.getBlockEntity(pos);
                if (be instanceof ColonyBlockEntity colonyBE) {
                    colonyBE.addFuel(foodTicks.get());
                    if (!player.isCreative()) {
                        itemStack.shrink(1);
                    }
                    return InteractionResult.SUCCESS;
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return state.getValue(ACTIVE);
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        attemptSpread(state, level, pos, random, 0.4f);
    }

    public void attemptSpread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, float baseChance) {
        if (!state.getValue(ACTIVE)) return;

        for (Direction direction : Direction.values()) {
            if (random.nextFloat() > baseChance) continue;

            BlockPos targetPos = pos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);
            
            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(targetState.getBlock());
            if (targetId != null && targetId.toString().equals(foodBlockId.get())) {
                if (getModNeighborCount(level, targetPos) <= 2) {
                    ResourceLocation resRL = new ResourceLocation(tunnelBlockId.get());
                    Block tunnelBlock = ForgeRegistries.BLOCKS.getValue(resRL);
                    if (tunnelBlock != null && tunnelBlock != net.minecraft.world.level.block.Blocks.AIR) {
                        level.setBlockAndUpdate(targetPos, tunnelBlock.defaultBlockState());
                    }
                }
            }
        }
    }

    public static int getModNeighborCount(Level level, BlockPos pos) {
        int count = 0;
        for (Direction dir : Direction.values()) {
            Block neighbor = level.getBlockState(pos.relative(dir)).getBlock();
            if (neighbor instanceof SpreadingBlock || neighbor instanceof ColonyBlock) {
                count++;
            }
        }
        return count;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ColonyBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, p, s, be) -> {
            if (be instanceof ColonyBlockEntity colonyBE) {
                colonyBE.tickServer();
                if (lvl.getGameTime() % 60 == 0 && s.getValue(ACTIVE)) {
                    attemptSpread(s, (ServerLevel) lvl, p, lvl.random, 0.40f);
                }
            }
        };
    }
}
