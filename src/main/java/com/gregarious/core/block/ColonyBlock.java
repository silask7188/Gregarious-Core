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
import net.minecraft.world.level.LevelAccessor;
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


public class ColonyBlock extends Block implements EntityBlock {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    
    private final Supplier<Integer> maxBlocks;
    private final Supplier<String> foodBlockId;
    private final Supplier<String> tunnelBlockId;
    private final Supplier<String> foodId;
    private final Supplier<Integer> foodTicks;
    private final Supplier<Integer> tickRate;
    private final Supplier<Long> energyCapacity;
    private final Supplier<Long> maxInputVoltage;

    public ColonyBlock(Properties properties, Supplier<Integer> maxBlocks, Supplier<String> foodBlockId,
                       Supplier<String> tunnelBlockId, Supplier<String> foodId,
                       Supplier<Integer> foodTicks, Supplier<Integer> tickRate,
                       Supplier<Long> energyCapacity, Supplier<Long> maxInputVoltage) {
        super(properties);
        this.maxBlocks = maxBlocks;
        this.foodBlockId = foodBlockId;
        this.tunnelBlockId = tunnelBlockId;
        this.foodId = foodId;
        this.foodTicks = foodTicks;
        this.tickRate = tickRate;
        this.energyCapacity = energyCapacity;
        this.maxInputVoltage = maxInputVoltage;
        this.registerDefaultState(this.stateDefinition.any().setValue(ACTIVE, false));
    }

    public int getMaxBlocks() {
        return maxBlocks.get();
    }

    public long getEnergyCapacity() {
        return energyCapacity.get();
    }

    public long getMaxInputVoltage() {
        return maxInputVoltage.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ACTIVE);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack itemStack = player.getItemInHand(hand);
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof ColonyBlockEntity colonyBE) {
            if (!level.isClientSide) {
                for (com.gregarious.core.recipe.ColonyGrowthRecipe recipe : colonyBE.getActiveRecipes()) {
                    if (recipe.getInputItem().test(itemStack)) {
                        colonyBE.addFuel(recipe.getFuelTicks());
                        if (!player.isCreative()) {
                            itemStack.shrink(1);
                        }
                        level.scheduleTick(pos, this, tickRate.get());
                        return InteractionResult.SUCCESS;
                    }
                }
            } else {
                for (com.gregarious.core.recipe.ColonyGrowthRecipe recipe : colonyBE.getActiveRecipes()) {
                    if (recipe.getInputItem().test(itemStack)) {
                        return InteractionResult.SUCCESS;
                    }
                }
            }
        }
        return InteractionResult.PASS;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return false;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        level.scheduleTick(pos, this, tickRate.get());
    }

    @Override
    public BlockState updateShape(BlockState state, Direction dir, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (!level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, tickRate.get());
        }
        return super.updateShape(state, dir, neighborState, level, pos, neighborPos);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        boolean needsAnotherTick = false;
        
        if (state.getValue(ACTIVE)) {
            if (attemptSpread(state, level, pos, random, 1.0f)) {
                needsAnotherTick = true;
            }
            if (hasFoodNeighbor(level, pos)) {
                needsAnotherTick = true;
            }
        }
        
        if (needsAnotherTick) {
            level.scheduleTick(pos, this, tickRate.get());
        }
    }
    
    private boolean hasFoodNeighbor(Level level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ColonyBlockEntity colonyBE)) return false;

        for (Direction dir : Direction.values()) {
            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos.relative(dir)).getBlock());
            if (targetId != null) {
                for (com.gregarious.core.recipe.ColonyGrowthRecipe recipe : colonyBE.getActiveRecipes()) {
                    if (recipe.getInputBlock().equals(targetId)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public boolean attemptSpread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, float baseChance) {
        if (!state.getValue(ACTIVE)) return false;

        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof ColonyBlockEntity colonyBE)) {
            return false;
        }
        if (colonyBE.getNetworkSize() >= colonyBE.getMaxBlocks()) {
            return false;
        }

        boolean spread = false;
        ResourceLocation resRL = new ResourceLocation(tunnelBlockId.get());
        Block tunnelBlock = ForgeRegistries.BLOCKS.getValue(resRL);
        if (tunnelBlock == null || tunnelBlock == net.minecraft.world.level.block.Blocks.AIR) {
            return false;
        }

        for (Direction direction : Direction.values()) {
            if (random.nextFloat() > baseChance) continue;

            BlockPos targetPos = pos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);
            
            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(targetState.getBlock());
            if (targetId != null) {
                boolean matchesFoodBlock = false;
                for (com.gregarious.core.recipe.ColonyGrowthRecipe recipe : colonyBE.getActiveRecipes()) {
                    if (recipe.getInputBlock().equals(targetId)) {
                        matchesFoodBlock = true;
                        break;
                    }
                }
                if (matchesFoodBlock) {
                    if (getModNeighborCount(level, targetPos, tunnelBlock) <= 2) {
                        ColonyBlockEntity otherColony = SpreadingBlock.getTouchingDifferentColony(level, targetPos, colonyBE);
                        if (otherColony != null) {
                            level.setBlockAndUpdate(targetPos, tunnelBlock.defaultBlockState().setValue(SpreadingBlock.ACTIVE, false));
                            colonyBE.addToNetwork(targetPos);
                            colonyBE.deactivateNetwork();
                            colonyBE.setFuelTicks(0);
                            otherColony.deactivateNetwork();
                            otherColony.setFuelTicks(0);
                            return false;
                        }
                        level.setBlockAndUpdate(targetPos, tunnelBlock.defaultBlockState().setValue(SpreadingBlock.ACTIVE, true));
                        colonyBE.addToNetwork(targetPos);
                        spread = true;
                    }
                }
            }
        }
        return spread;
    }

    public static int getModNeighborCount(Level level, BlockPos pos, Block targetBlock) {
        int count = 0;
        String targetBlockId = ForgeRegistries.BLOCKS.getKey(targetBlock).toString();
        for (Direction dir : Direction.values()) {
            Block neighbor = level.getBlockState(pos.relative(dir)).getBlock();
            if (neighbor == targetBlock) {
                count++;
            } else if (neighbor instanceof ColonyBlock colonyBlock) {
                if (colonyBlock.getTunnelBlockId().equals(targetBlockId)) {
                    count++;
                }
            }
        }
        return count;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ColonyBlockEntity(pos, state);
    }

    @Override
    public void onRemove(BlockState pState, Level pLevel, BlockPos pPos, BlockState pNewState, boolean pIsMoving) {
        if (pState.getBlock() != pNewState.getBlock()) {
            BlockEntity blockEntity = pLevel.getBlockEntity(pPos);
            if (blockEntity instanceof ColonyBlockEntity colonyBE) {
                colonyBE.deactivateNetwork();
            }
            super.onRemove(pState, pLevel, pPos, pNewState, pIsMoving);
        }
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : (lvl, p, s, be) -> {
            if (be instanceof ColonyBlockEntity colonyBE) {
                colonyBE.tickServer();
            }
        };
    }

    public String getFoodId() {
        return foodId.get();
    }

    public int getFoodTicks() {
        return foodTicks.get();
    }

    public int getTickRate() {
        return tickRate.get();
    }

    public String getFoodBlockId() {
        return foodBlockId.get();
    }

    public String getTunnelBlockId() {
        return tunnelBlockId.get();
    }
}
