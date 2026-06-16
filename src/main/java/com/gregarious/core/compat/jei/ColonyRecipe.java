package com.gregarious.core.compat.jei;

import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.block.TunnelBlock;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import java.util.List;

public record ColonyRecipe(
    ColonyBlock colonyBlock,
    TunnelBlock tunnelBlock,
    ItemStack colonyItem,
    ItemStack tunnelItem,
    ItemStack foodItem,
    ItemStack foodBlockItem,
    List<ItemStack> dropItems,
    int maxBlocks,
    FluidStack inputFluid,
    long inputEnergy,
    int fuelTicks
) {}
