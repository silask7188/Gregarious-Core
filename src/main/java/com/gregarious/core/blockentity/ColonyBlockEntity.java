package com.gregarious.core.blockentity;

import com.gregarious.core.block.ColonyBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ColonyBlockEntity extends BlockEntity {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "gregarious");
    public static RegistryObject<BlockEntityType<ColonyBlockEntity>> COLONY_TYPE = BLOCK_ENTITIES.register("colony",
            () -> BlockEntityType.Builder.of(ColonyBlockEntity::new).build(null)
    );

    private int fuelTicks = 0;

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
    }

    private void updateState() {
        if (level == null) return;
        BlockState state = level.getBlockState(worldPosition);
        if (state.getBlock() instanceof ColonyBlock) {
            boolean shouldBeActive = fuelTicks > 0;
            if (state.getValue(ColonyBlock.ACTIVE) != shouldBeActive) {
                level.setBlockAndUpdate(worldPosition, state.setValue(ColonyBlock.ACTIVE, shouldBeActive));
            }
        }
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
}