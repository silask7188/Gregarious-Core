package com.gregarious.core.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import com.gregarious.core.blockentity.ColonyBlockEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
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


public class TunnelBlock extends SpreadingBlock {
    private final Supplier<String> foodBlockId;
    private final Supplier<String> tunnelBlockId;
    private final Supplier<Float> bloomChance;
    private final Supplier<Integer> regrowTicks;
    private final Supplier<Integer> tickRate;
    private final Supplier<Integer> neighborLimit;
    private final Supplier<Float> branchingChance;
    private final Supplier<java.util.List<com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop>> bloomDrops;
    public static final BooleanProperty CAN_REGEN = BooleanProperty.create(
            "can_regen");
    public static final BooleanProperty BLOOM = BooleanProperty.create(
            "bloom");

    public TunnelBlock(Properties properties,
                       Supplier<String> foodBlockId,
                       Supplier<String> tunnelBlockId,
                       Supplier<Float> bloomChance,
                       Supplier<Integer> regrowTicks,
                       Supplier<Integer> tickRate,
                       Supplier<Integer> neighborLimit,
                       Supplier<Float> branchingChance,
                       Supplier<java.util.List<com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop>> bloomDrops) {
        super(properties);
        this.foodBlockId = foodBlockId;
        this.tunnelBlockId = tunnelBlockId;
        this.bloomChance = bloomChance;
        this.regrowTicks = regrowTicks;
        this.tickRate = tickRate;
        this.neighborLimit = neighborLimit;
        this.branchingChance = branchingChance;
        this.bloomDrops = bloomDrops;
        this.registerDefaultState(this.stateDefinition.any()
                .setValue(BLOOM, false)
                .setValue(CAN_REGEN, false)
                .setValue(ACTIVE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(BLOOM, CAN_REGEN);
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

        if (state.getValue(CAN_REGEN) && !state.getValue(BLOOM)) {
            float prob = (float) tickRate.get() / regrowTicks.get();
            if (random.nextFloat() < prob) {
                level.setBlockAndUpdate(pos, state.setValue(BLOOM, true));
            } else {
                needsAnotherTick = true;
            }
        }

        if (needsAnotherTick) {
            level.scheduleTick(pos, this, tickRate.get());
        }
    }

    @SuppressWarnings("deprecation")
    @Override
    public @NotNull InteractionResult use(BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand,
                                          BlockHitResult hit) {
        if (state.getValue(BLOOM)) {
            if (!level.isClientSide()) {
                Direction hitFace = hit.getDirection();
                java.util.List<com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop> drops = bloomDrops.get();
                if (drops.isEmpty()) {
                    Block.popResourceFromFace(level, pos, hitFace,
                            new ItemStack(net.minecraft.world.item.Items.APPLE));
                } else {
                    for (com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop drop : drops) {
                        if (level.random.nextFloat() < drop.chance()) {
                            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(drop.itemId()));
                            if (item != null && item != net.minecraft.world.item.Items.AIR) {
                                int count = drop.minCount();
                                if (drop.maxCount() > drop.minCount()) {
                                    count += level.random.nextInt(drop.maxCount() - drop.minCount() + 1);
                                }
                                Block.popResourceFromFace(level, pos, hitFace, new ItemStack(item, count));
                            }
                        }
                    }
                }
                level.setBlockAndUpdate(pos, state.setValue(BLOOM, false));
                level.scheduleTick(pos, this, tickRate.get()); // Schedule tick to start regrowing
            }
            return InteractionResult.sidedSuccess(level.isClientSide());
        }
        return super.use(state, level, pos, player, hand, hit);
    }

    private boolean hasFoodNeighbor(Level level, BlockPos pos) {
        ColonyBlockEntity colonyBE = findParentColony(level, pos);
        for (Direction dir : Direction.values()) {
            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(level.getBlockState(pos.relative(dir)).getBlock());
            if (targetId != null) {
                if (colonyBE != null) {
                    for (com.gregarious.core.recipe.ColonyGrowthRecipe recipe : colonyBE.getActiveRecipes()) {
                        if (recipe.getInputBlock().equals(targetId)) {
                            return true;
                        }
                    }
                } else {
                    if (targetId.toString().equals(foodBlockId.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private boolean attemptSpread(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, float baseChance) {
        if (!state.getValue(ACTIVE)) return false;

        // Check if colony is at capacity
        ColonyBlockEntity colonyBE = findParentColony(level, pos);
        if (colonyBE != null) {
            if (colonyBE.getNetworkSize() >= colonyBE.getMaxBlocks()) {
                return false;
            }
        } else {
            return false;
        }

        Block selfBlock = state.getBlock();

        // Only tips (blocks with <= 1 mod neighbors of the same species) should spread.
        if (ColonyBlock.getModNeighborCount(level, pos, selfBlock) > 1) {
            return false;
        }

        java.util.List<Direction> validDirections = new java.util.ArrayList<>();
        for (Direction direction : Direction.values()) {
            BlockPos targetPos = pos.relative(direction);
            BlockState targetState = level.getBlockState(targetPos);

            ResourceLocation targetId = ForgeRegistries.BLOCKS.getKey(targetState.getBlock());
            if (targetId != null) {
                boolean matchesFoodBlock = false;
                if (colonyBE != null) {
                    for (com.gregarious.core.recipe.ColonyGrowthRecipe recipe : colonyBE.getActiveRecipes()) {
                        if (recipe.getInputBlock().equals(targetId)) {
                            matchesFoodBlock = true;
                            break;
                        }
                    }
                } else {
                    matchesFoodBlock = targetId.toString().equals(foodBlockId.get());
                }
                if (matchesFoodBlock) {
                    if (ColonyBlock.getModNeighborCount(level, targetPos, selfBlock) <= neighborLimit.get()) {
                        validDirections.add(direction);
                    }
                }
            }
        }

        if (validDirections.isEmpty()) {
            return false;
        }

        boolean spread = false;
        // Select a primary direction to continue the branch
        int primaryIndex = random.nextInt(validDirections.size());
        Direction primaryDir = validDirections.get(primaryIndex);

        if (random.nextFloat() <= baseChance) {
            if (spreadTo(level, pos.relative(primaryDir), random, colonyBE)) {
                spread = true;
            }
        }

        // For all other directions, attempt to branch with branchingChance
        float branchC = branchingChance.get();
        for (int i = 0; i < validDirections.size(); i++) {
            if (i == primaryIndex) continue;
            if (random.nextFloat() < branchC) {
                if (spreadTo(level, pos.relative(validDirections.get(i)), random, colonyBE)) {
                    spread = true;
                }
            }
        }

        return spread;
    }

    private boolean spreadTo(ServerLevel level, BlockPos targetPos, RandomSource random, ColonyBlockEntity colonyBE) {
        if (colonyBE.getNetworkSize() >= colonyBE.getMaxBlocks()) {
            return false;
        }
        String resultId = tunnelBlockId.get();
        ResourceLocation resRL = new ResourceLocation(resultId);
        Block resultBlock = ForgeRegistries.BLOCKS.getValue(resRL);
        if (resultBlock != null && resultBlock != net.minecraft.world.level.block.Blocks.AIR) {
            ColonyBlockEntity otherColony = SpreadingBlock.getTouchingDifferentColony(level, targetPos, colonyBE);
            if (otherColony != null) {
                level.setBlockAndUpdate(targetPos,
                        resultBlock.defaultBlockState()
                                .setValue(BLOOM, false)
                                .setValue(CAN_REGEN, false)
                                .setValue(ACTIVE, false));
                colonyBE.addToNetwork(targetPos);
                colonyBE.deactivateNetwork();
                colonyBE.setFuelTicks(0);
                otherColony.deactivateNetwork();
                otherColony.setFuelTicks(0);
                return false;
            }
            float rand = random.nextFloat();
            float bloomC = bloomChance.get();
            level.setBlockAndUpdate(targetPos,
                    resultBlock.defaultBlockState()
                            .setValue(BLOOM, rand < bloomC)
                            .setValue(CAN_REGEN, rand < bloomC)
                            .setValue(ACTIVE, true));
            colonyBE.addToNetwork(targetPos);
            return true;
        }
        return false;
    }

    public String getFoodBlockId() {
        return foodBlockId.get();
    }

    public String getTunnelBlockId() {
        return tunnelBlockId.get();
    }

    public float getBloomChance() {
        return bloomChance.get();
    }

    public int getRegrowTicks() {
        return regrowTicks.get();
    }

    public int getTickRate() {
        return tickRate.get();
    }

    public int getNeighborLimit() {
        return neighborLimit.get();
    }

    public float getBranchingChance() {
        return branchingChance.get();
    }

    public java.util.List<com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop> getBloomDrops() {
        return bloomDrops.get();
    }

    private ColonyBlockEntity findParentColony(Level level, BlockPos pos) {
        java.util.Set<BlockPos> visited = new java.util.HashSet<>();
        java.util.Queue<BlockPos> queue = new java.util.LinkedList<>();
        queue.add(pos);
        visited.add(pos);

        while (!queue.isEmpty()) {
            BlockPos current = queue.poll();
            BlockState state = level.getBlockState(current);
            if (state.getBlock() instanceof ColonyBlock) {
                net.minecraft.world.level.block.entity.BlockEntity be = level.getBlockEntity(current);
                if (be instanceof ColonyBlockEntity colonyBE) {
                    return colonyBE;
                }
            }
            if (state.getBlock() instanceof SpreadingBlock || state.getBlock() instanceof ColonyBlock) {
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
}