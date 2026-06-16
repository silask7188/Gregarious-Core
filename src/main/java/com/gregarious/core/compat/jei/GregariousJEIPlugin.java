package com.gregarious.core.compat.jei;

import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.block.TunnelBlock;
import com.gregarious.core.recipe.ColonyGrowthRecipe;
import com.gregarious.core.registry.ModRecipes;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

@JeiPlugin
public class GregariousJEIPlugin implements IModPlugin {
    private static final ResourceLocation UID = new ResourceLocation("gregarious:jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        
        ItemStack colonyIcon = ItemStack.EMPTY;
        for (Block block : ForgeRegistries.BLOCKS) {
            if (colonyIcon.isEmpty() && block instanceof ColonyBlock) {
                colonyIcon = new ItemStack(block);
                break;
            }
        }

        registration.addRecipeCategories(new ColonyRecipeCategory(helper, colonyIcon));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return;
        var recipeManager = connection.getRecipeManager();
        
        List<ColonyRecipe> recipes = new ArrayList<>();

        for (var baseRecipe : recipeManager.getAllRecipesFor(ModRecipes.COLONY_GROWTH_TYPE.get())) {
            if (baseRecipe instanceof ColonyGrowthRecipe) {
                ColonyGrowthRecipe growthRecipe = (ColonyGrowthRecipe) baseRecipe;
                Block colonyBlock = ForgeRegistries.BLOCKS.getValue(growthRecipe.getColonyBlock());
                Block inputBlock = ForgeRegistries.BLOCKS.getValue(growthRecipe.getInputBlock());
                
                if (colonyBlock instanceof ColonyBlock cb) {
                    Block tunnelBlock = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(cb.getTunnelBlockId()));
                    if (tunnelBlock instanceof TunnelBlock tb) {
                        
                        ItemStack foodStack = ItemStack.EMPTY;
                        ItemStack[] items = growthRecipe.getInputItem().getItems();
                        if (items.length > 0) {
                            foodStack = items[0];
                        }
                        
                        List<ItemStack> drops = new ArrayList<>();
                        List<com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop> configDrops = tb.getBloomDrops();
                        if (configDrops.isEmpty()) {
                            drops.add(new ItemStack(net.minecraft.world.item.Items.APPLE));
                        } else {
                            for (com.gregarious.core.kubejs.TunnelBlockBuilder.BloomDrop drop : configDrops) {
                                Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(drop.itemId()));
                                if (item != null && item != net.minecraft.world.item.Items.AIR) {
                                    drops.add(new ItemStack(item, drop.maxCount()));
                                }
                            }
                        }
                        
                        recipes.add(new ColonyRecipe(
                                cb,
                                tb,
                                new ItemStack(cb),
                                new ItemStack(tb),
                                foodStack,
                                new ItemStack(inputBlock),
                                drops,
                                cb.getMaxBlocks(),
                                growthRecipe.getInputFluid(),
                                growthRecipe.getInputEnergy(),
                                growthRecipe.getFuelTicks()
                        ));
                    }
                }
            }
        }

        registration.addRecipes(ColonyRecipeCategory.TYPE, recipes);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (Block block : ForgeRegistries.BLOCKS) {
            if (block instanceof ColonyBlock || block instanceof TunnelBlock) {
                registration.addRecipeCatalyst(new ItemStack(block), ColonyRecipeCategory.TYPE);
            }
        }
    }
}
