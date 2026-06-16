package com.gregarious.core.compat.jade;

import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.blockentity.ColonyBlockEntity;
import com.gregarious.core.recipe.ColonyGrowthRecipe;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fml.ModList;
import snownee.jade.api.*;
import snownee.jade.api.config.IPluginConfig;

import java.util.List;

@WailaPlugin
public class GregariousJadePlugin implements IWailaPlugin {
    
    private static final ResourceLocation UID = new ResourceLocation("gregarious:colony_info");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(new IServerDataProvider<BlockAccessor>() {
            @Override
            public void appendServerData(CompoundTag data, BlockAccessor accessor) {
                if (accessor.getBlockEntity() instanceof ColonyBlockEntity colonyBE) {
                    data.putInt("FuelTicks", colonyBE.getFuelTicks());
                    data.putInt("NetworkSize", colonyBE.getNetworkSize());
                    data.putInt("MaxBlocks", colonyBE.getMaxBlocks());
                    data.putLong("ColonyPos", colonyBE.getBlockPos().asLong());

                    // Items
                    ItemStack stack = colonyBE.getItemHandler().getStackInSlot(0);
                    if (!stack.isEmpty()) {
                        data.put("StoredItem", stack.save(new CompoundTag()));
                    }
                    
                    // Fluids
                    FluidStack fluid = colonyBE.getFluidTank().getFluid();
                    if (!fluid.isEmpty()) {
                        data.put("StoredFluid", fluid.writeToNBT(new CompoundTag()));
                    }
                    data.putInt("FluidAmount", colonyBE.getFluidTank().getFluidAmount());
                    data.putInt("FluidCapacity", colonyBE.getFluidTank().getCapacity());
                    
                    // Energy
                    data.putLong("StoredEU", colonyBE.getStoredEU());
                    data.putLong("EnergyCapacity", colonyBE.getEnergyCapacity());
                }
            }

            @Override
            public ResourceLocation getUid() {
                return UID;
            }
        }, ColonyBlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        IBlockComponentProvider provider = new IBlockComponentProvider() {
            @Override
            public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
                if (accessor.getBlock() instanceof ColonyBlock) {
                    CompoundTag data = accessor.getServerData();
                    int fuel = 0;
                    int size = 0;
                    int max = 0;
                    if (data.contains("FuelTicks")) {
                        fuel = data.getInt("FuelTicks");
                        size = data.getInt("NetworkSize");
                        max = data.getInt("MaxBlocks");
                    } else if (accessor.getBlockEntity() instanceof ColonyBlockEntity colonyBE) {
                        fuel = colonyBE.getFuelTicks();
                        size = colonyBE.getNetworkSize();
                        max = colonyBE.getMaxBlocks();
                    }

                    // Display general status
                    tooltip.add(Component.literal("§eStatus: §f" + (fuel > 0 ? "§aActive" : "§cInactive (No Fuel)")));
                    tooltip.add(Component.literal("§eFuel: §f" + fuel + " ticks (" + (fuel / 20) + "s)"));
                    tooltip.add(Component.literal("§eNetwork Size: §f" + size + " / " + max + " blocks"));

                    // Display stored resources
                    tooltip.add(Component.literal("§eStored Resources:"));
                    
                    // Stored Item
                    if (data.contains("StoredItem")) {
                        ItemStack item = ItemStack.of(data.getCompound("StoredItem"));
                        if (!item.isEmpty()) {
                            tooltip.add(Component.literal("  §7Items: §f" + item.getCount() + "x " + item.getHoverName().getString()));
                        } else {
                            tooltip.add(Component.literal("  §7Items: §8Empty"));
                        }
                    } else {
                        tooltip.add(Component.literal("  §7Items: §8Empty"));
                    }

                    // Stored Fluid
                    if (data.contains("FluidAmount")) {
                        int amount = data.getInt("FluidAmount");
                        int cap = data.getInt("FluidCapacity");
                        if (data.contains("StoredFluid")) {
                            FluidStack fluid = FluidStack.loadFluidStackFromNBT(data.getCompound("StoredFluid"));
                            if (!fluid.isEmpty()) {
                                tooltip.add(Component.literal("  §7Fluid: §9" + fluid.getDisplayName().getString() + " §7(" + amount + " / " + cap + " mB)"));
                            } else {
                                tooltip.add(Component.literal("  §7Fluid: §8Empty"));
                            }
                        } else {
                            tooltip.add(Component.literal("  §7Fluid: §8Empty"));
                        }
                    } else {
                        tooltip.add(Component.literal("  §7Fluid: §8Empty"));
                    }

                    // Stored Energy
                    if (ModList.get().isLoaded("gtceu") && data.contains("StoredEU")) {
                        long storedEU = data.getLong("StoredEU");
                        long capEU = data.getLong("EnergyCapacity");
                        tooltip.add(Component.literal("  §7Energy: §b" + storedEU + " / " + capEU + " EU"));
                    }

                    // Display recipe/needs details
                    if (accessor.getBlockEntity() instanceof ColonyBlockEntity colonyBE) {
                        List<ColonyGrowthRecipe> recipes = colonyBE.getActiveRecipes();
                        if (!recipes.isEmpty()) {
                            ColonyGrowthRecipe recipe = recipes.get(0);
                            tooltip.add(Component.literal("§eGrowth Requirements:"));
                            if (!recipe.getInputItem().isEmpty()) {
                                ItemStack[] matching = recipe.getInputItem().getItems();
                                if (matching.length > 0) {
                                    tooltip.add(Component.literal("  §7Input: §f" + matching[0].getHoverName().getString()));
                                }
                            }
                            if (!recipe.getInputFluid().isEmpty()) {
                                tooltip.add(Component.literal("  §7Fluid: §9" + recipe.getInputFluid().getDisplayName().getString() + " §7(" + recipe.getInputFluid().getAmount() + " mB)"));
                            }
                            if (recipe.getInputEnergy() > 0) {
                                tooltip.add(Component.literal("  §7Energy: §b" + recipe.getInputEnergy() + " EU"));
                            }
                            tooltip.add(Component.literal("  §7Provides: §a+" + recipe.getFuelTicks() + " ticks"));
                        }
                    }
                }
            }

            @Override
            public ResourceLocation getUid() {
                return UID;
            }
        };

        registration.registerBlockComponent(provider, ColonyBlock.class);
    }
}
