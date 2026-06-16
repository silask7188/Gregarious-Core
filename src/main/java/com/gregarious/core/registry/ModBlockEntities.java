package com.gregarious.core.registry;

import com.gregarious.core.blockentity.ColonyBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "gregarious");

    public static final RegistryObject<BlockEntityType<ColonyBlockEntity>> COLONY_TYPE =
            BLOCK_ENTITIES.register("colony",
                    () -> BlockEntityType.Builder.of(ColonyBlockEntity::new).build(null)
            );
}