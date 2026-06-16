package com.gregarious.core.blockentity;

import com.gregarious.core.registry.ModBlockEntities;
import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.block.SpreadingBlock;
import com.gregarious.core.recipe.ColonyGrowthRecipe;
import com.gregarious.core.registry.ModRecipes;
import com.gregtechceu.gtceu.api.capability.forge.GTCapability;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.fluids.capability.IFluidHandler.FluidAction;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.network.Connection;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemStackHandler;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;




public class ColonyBlockEntity extends BlockEntity {

    private int fuelTicks = 0;
    private Set<BlockPos> network = new HashSet<>();
    private int clientNetworkSize = 0;
    private long storedEU = 0;

    public ColonyBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.COLONY_TYPE.get(), pos, state);
    }

    public void addFuel(int ticks) {
        boolean wasEmpty = this.fuelTicks == 0;
        this.fuelTicks += ticks;

        if (wasEmpty) {
            updateState();
        }
        setChanged();
    }

    private final ItemStackHandler itemHandler = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            for (ColonyGrowthRecipe recipe : getActiveRecipes()) {
                if (recipe.getInputItem().test(stack)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        protected void onContentsChanged(int slot) {
            markDirtyAndSync();
        }
    };

    private final FluidTank fluidTank = new FluidTank(16000) {
        @Override
        public boolean isFluidValid(FluidStack stack) {
            for (ColonyGrowthRecipe recipe : getActiveRecipes()) {
                if (!recipe.getInputFluid().isEmpty() && recipe.getInputFluid().getFluid() == stack.getFluid()) {
                    return true;
                }
            }
            return false;
        }

        @Override
        protected void onContentsChanged() {
            markDirtyAndSync();
        }
    };

    public ItemStackHandler getItemHandler() {
        return itemHandler;
    }

    public FluidTank getFluidTank() {
        return fluidTank;
    }

    public long getStoredEU() {
        return storedEU;
    }

    public long getEnergyCapacity() {
        if (level != null) {
            BlockState state = level.getBlockState(worldPosition);
            if (state.getBlock() instanceof ColonyBlock colonyBlock) {
                return colonyBlock.getEnergyCapacity();
            }
        }
        return 100000L;
    }

    public List<ColonyGrowthRecipe> getActiveRecipes() {
        if (level == null) return Collections.emptyList();
        ResourceLocation blockId = ForgeRegistries.BLOCKS.getKey(getBlockState().getBlock());
        if (blockId == null) return Collections.emptyList();
        
        List<ColonyGrowthRecipe> list = new ArrayList<>();
        for (Recipe<?> recipe : level.getRecipeManager().getAllRecipesFor(ModRecipes.COLONY_GROWTH_TYPE.get())) {
            if (recipe instanceof ColonyGrowthRecipe growthRecipe) {
                if (growthRecipe.getColonyBlock().equals(blockId)) {
                    list.add(growthRecipe);
                }
            }
        }
        return list;
    }

    public void markDirtyAndSync() {
        setChanged();
        if (level != null && !level.isClientSide) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    private LazyOptional<IItemHandler> lazyItemHandler = LazyOptional.empty();
    private LazyOptional<IFluidHandler> lazyFluidHandler = LazyOptional.empty();
    private LazyOptional<?> lazyGTEnergyHandler = LazyOptional.empty();

    @Override
    public void onLoad() {
        super.onLoad();
        lazyItemHandler = LazyOptional.of(() -> itemHandler);
        lazyFluidHandler = LazyOptional.of(() -> fluidTank);
        if (ModList.get().isLoaded("gtceu")) {
            long cap = getEnergyCapacity();
            long volt = 32L;
            if (level != null) {
                BlockState state = level.getBlockState(worldPosition);
                if (state.getBlock() instanceof ColonyBlock colonyBlock) {
                    volt = colonyBlock.getMaxInputVoltage();
                }
            }
            this.lazyGTEnergyHandler = com.gregarious.core.compat.gtceu.GTCeuCompat.createEnergyContainer(
                    cap,
                    volt,
                    () -> this.storedEU,
                    (val) -> {
                        this.storedEU = val;
                        markDirtyAndSync();
                    },
                    this::markDirtyAndSync
            );
        }
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        lazyItemHandler.invalidate();
        lazyFluidHandler.invalidate();
        if (lazyGTEnergyHandler != null) lazyGTEnergyHandler.invalidate();
    }

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        if (cap == ForgeCapabilities.ITEM_HANDLER) {
            return lazyItemHandler.cast();
        }
        if (cap == ForgeCapabilities.FLUID_HANDLER) {
            return lazyFluidHandler.cast();
        }
        if (ModList.get().isLoaded("gtceu") && cap == GTCapability.CAPABILITY_ENERGY_CONTAINER) {
            return lazyGTEnergyHandler.cast();
        }

        return super.getCapability(cap, side);
    }

    public void tickServer() {
        if (fuelTicks > 0) {
            fuelTicks--;
            if (fuelTicks == 0) {
                updateState();
                markDirtyAndSync();
            }
        }

        if (fuelTicks <= 40) {
            tryConsumeRecipe();
        }

        if (level != null && level.getGameTime() % 100 == 0) {
            rebuildNetwork();
        }
    }

    private void rebuildNetwork() {
        if (level == null) return;

        BlockState colonyState = level.getBlockState(worldPosition);
        if (!(colonyState.getBlock() instanceof ColonyBlock colonyBlock)) return;

        boolean isActive = fuelTicks > 0;
        int maxBlocks = colonyBlock.getMaxBlocks();

        net.minecraft.world.level.block.Block tunnelBlock = ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(colonyBlock.getTunnelBlockId()));
        if (tunnelBlock == null || tunnelBlock == net.minecraft.world.level.block.Blocks.AIR) return;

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

                    if (isActive && state.getBlock() instanceof ColonyBlock && !neighbor.equals(worldPosition)) {
                        triggerColonyCollision(neighbor);
                        return;
                    }

                    if (isActive && state.getBlock() instanceof SpreadingBlock && state.getBlock() != tunnelBlock) {
                        ColonyBlockEntity otherColonyBE = SpreadingBlock.findParentColonyForBlock(level, neighbor);
                        if (otherColonyBE != null) {
                            triggerColonyCollision(otherColonyBE.getBlockPos());
                        }
                        return;
                    }

                    if (state.getBlock() == tunnelBlock) {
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
                if (state.getBlock() == tunnelBlock && state.getValue(SpreadingBlock.ACTIVE)) {
                    level.setBlock(oldPos, state.setValue(SpreadingBlock.ACTIVE, false), 3);
                }
            }
        }

        this.network = newNetwork;
    }

    private void triggerColonyCollision(BlockPos enemyPos) {
        deactivateNetwork();
        this.fuelTicks = 0;
        updateState();
        if (level != null) {
            BlockEntity otherBE = level.getBlockEntity(enemyPos);
            if (otherBE instanceof ColonyBlockEntity otherColonyBE) {
                otherColonyBE.deactivateNetwork();
                otherColonyBE.setFuelTicks(0);
            }
        };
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
                level.setBlock(worldPosition, state.setValue(ColonyBlock.ACTIVE, shouldBeActive), 3);
            }
        }
        rebuildNetwork();
    }

    @Override
    public void load(CompoundTag nbt) {
        super.load(nbt);
        this.fuelTicks = nbt.getInt("FuelTicks");
        this.itemHandler.deserializeNBT(nbt.getCompound("Inventory"));
        this.fluidTank.readFromNBT(nbt.getCompound("Fluid"));
        this.storedEU = nbt.getLong("StoredEU");
    }

    @Override
    protected void saveAdditional(CompoundTag nbt) {
        super.saveAdditional(nbt);
        nbt.putInt("FuelTicks", fuelTicks);
        nbt.put("Inventory", itemHandler.serializeNBT());
        nbt.put("Fluid", fluidTank.writeToNBT(new CompoundTag()));
        nbt.putLong("StoredEU", storedEU);
    }

    public int getFuelTicks() {
        return this.fuelTicks;
    }

    public void setFuelTicks(int ticks) {
        boolean changed = this.fuelTicks != ticks;
        this.fuelTicks = ticks;
        if (changed) {
            updateState();
            setChanged();
        }
    }

    private boolean tryConsumeRecipe() {
        for (ColonyGrowthRecipe recipe : getActiveRecipes()) {
            Ingredient inputItem = recipe.getInputItem();
            ItemStack slotItem = itemHandler.getStackInSlot(0);
            if (!inputItem.isEmpty()) {
                if (!inputItem.test(slotItem) || slotItem.getCount() < 1) {
                    continue;
                }
            }
            
            FluidStack inputFluid = recipe.getInputFluid();
            if (!inputFluid.isEmpty()) {
                if (fluidTank.getFluid().getFluid() != inputFluid.getFluid() || fluidTank.getFluidAmount() < inputFluid.getAmount()) {
                    continue;
                }
            }
            
            long inputEnergy = recipe.getInputEnergy();
            if (this.storedEU < inputEnergy) {
                continue;
            }
            
            if (!inputItem.isEmpty()) {
                itemHandler.extractItem(0, 1, false);
            }
            if (!inputFluid.isEmpty()) {
                fluidTank.drain(inputFluid, FluidAction.EXECUTE);
            }
            if (inputEnergy > 0) {
                this.storedEU -= inputEnergy;
            }
            
            addFuel(recipe.getFuelTicks());
            return true;
        }
        return false;
    }

    public int getNetworkSize() {
        if (level != null && level.isClientSide()) {
            return this.clientNetworkSize;
        }
        return this.network.size();
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        tag.putInt("NetworkSize", this.network.size());
        return tag;
    }

    @Override
    public void onDataPacket(Connection net, ClientboundBlockEntityDataPacket pkt) {
        CompoundTag tag = pkt.getTag();
        if (tag != null) {
            load(tag);
            if (tag.contains("NetworkSize")) {
                this.clientNetworkSize = tag.getInt("NetworkSize");
            }
        }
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

    public void addToNetwork(BlockPos newPos) {
        if (this.network.add(newPos)) {
            if (level != null && !level.isClientSide()) {
                BlockState state = level.getBlockState(newPos);
                boolean isActive = fuelTicks > 0;
                if (state.getBlock() instanceof SpreadingBlock && state.getValue(SpreadingBlock.ACTIVE) != isActive) {
                    level.setBlock(newPos, state.setValue(SpreadingBlock.ACTIVE, isActive), 3);
                }
            }
            setChanged();
        }
    }
}