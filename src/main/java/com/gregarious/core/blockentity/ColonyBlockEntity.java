package com.gregarious.core.blockentity;

import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.block.SpreadingBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

public class ColonyBlockEntity extends BlockEntity {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "gregarious");
    public static RegistryObject<BlockEntityType<ColonyBlockEntity>> COLONY_TYPE = BLOCK_ENTITIES.register("colony",
            () -> BlockEntityType.Builder.of(ColonyBlockEntity::new).build(null)
    );

    private int fuelTicks = 0;
    private Set<BlockPos> network = new HashSet<>();

    public ColonyBlockEntity(BlockPos pos, BlockState state) {
        super(COLONY_TYPE.get(), pos, state);
    }

    public void addFuel(int ticks) {
        this.fuelTicks += ticks;
        updateState();
        setChanged();
    }

    public void tickServer() {
        if (fuelTicks > 0) {
            fuelTicks--;
            if (fuelTicks == 0) {
                updateState();
            }
            setChanged();
        }

        if (level != null && level.getGameTime() % 20 == 0) { // Every 1 second
            rebuildNetwork();
        }
    }

    private void rebuildNetwork() {
        if (level == null) return;

        BlockState colonyState = level.getBlockState(worldPosition);
        if (!(colonyState.getBlock() instanceof ColonyBlock colonyBlock)) return;

        boolean isActive = fuelTicks > 0;
        int maxBlocks = colonyBlock.getMaxBlocks();

        Set<BlockPos> newNetwork = new HashSet<>();
        Queue<BlockPos> queue = new LinkedList<>();

        queue.add(worldPosition);
        newNetwork.add(worldPosition);

        while (!queue.isEmpty() && newNetwork.size() < maxBlocks) {
            BlockPos current = queue.poll();

            for (Direction dir : Direction.values()) {
                BlockPos neighbor = current.relative(dir);
                if (!newNetwork.contains(neighbor)) {
                    if (!level.isLoaded(neighbor)) continue;

                    BlockState state = level.getBlockState(neighbor);
                    if (state.getBlock() instanceof SpreadingBlock) {
                        newNetwork.add(neighbor);
                        queue.add(neighbor);

                        if (state.getValue(SpreadingBlock.ACTIVE) != isActive) {
                            level.setBlock(neighbor, state.setValue(SpreadingBlock.ACTIVE, isActive), 3);
                        }
                    }
                }
                if (newNetwork.size() >= maxBlocks) break;
            }
        }

        for (BlockPos oldPos : this.network) {
            if (!newNetwork.contains(oldPos) && level.isLoaded(oldPos)) {
                BlockState state = level.getBlockState(oldPos);
                if (state.getBlock() instanceof SpreadingBlock && state.getValue(SpreadingBlock.ACTIVE)) {
                    level.setBlock(oldPos, state.setValue(SpreadingBlock.ACTIVE, false), 3);
                }
            }
        }

        this.network = newNetwork;
    }

    public void deactivateNetwork() {
        if (level == null) return;
        for (BlockPos oldPos : this.network) {
            if (level.isLoaded(oldPos)) {
                BlockState state = level.getBlockState(oldPos);
                if (state.getBlock() instanceof SpreadingBlock && state.getValue(SpreadingBlock.ACTIVE)) {
                    level.setBlock(oldPos, state.setValue(SpreadingBlock.ACTIVE, false), 3);
                }
            }
        }
        this.network.clear();
    }

    private void updateState() {
        if (level == null) return;
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof ColonyBlock) {
            boolean shouldBeActive = fuelTicks > 0;
            if (state.getValue(ColonyBlock.ACTIVE) != shouldBeActive) {
                level.setBlockAndUpdate(worldPosition, state.setValue(ColonyBlock.ACTIVE, shouldBeActive));
                level.sendBlockUpdated(worldPosition, state, state.setValue(ColonyBlock.ACTIVE, shouldBeActive), 3);
            }
        }
        rebuildNetwork();
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        this.fuelTicks = nbt.getInt("FuelTicks");
    }

    @Override
    protected void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        nbt.putInt("FuelTicks", fuelTicks);
    }

    public int getFuelTicks() {
        return this.fuelTicks;
    }

    public int getNetworkSize() {
        return this.network.size();
    }

    public int getMaxBlocks() {
        if (level != null) {
            BlockState state = level.getBlockState(worldPosition);
            if (state.getBlock() instanceof ColonyBlock colonyBlock) {
                return colonyBlock.getMaxBlocks();
            }
        }
        return 0;
    }
}