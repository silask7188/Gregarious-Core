package com.gregarious.core.recipe;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.gregarious.core.registry.ModRecipes;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

public class ColonyGrowthRecipe implements Recipe<Container> {
    private final ResourceLocation id;
    private final ResourceLocation colonyBlock;
    private final ResourceLocation inputBlock;
    private final Ingredient inputItem;
    private final FluidStack inputFluid;
    private final long inputEnergy;
    private final int fuelTicks;

    public ColonyGrowthRecipe(ResourceLocation id, ResourceLocation colonyBlock, ResourceLocation inputBlock,
                              Ingredient inputItem, FluidStack inputFluid, long inputEnergy, int fuelTicks) {
        this.id = id;
        this.colonyBlock = colonyBlock;
        this.inputBlock = inputBlock;
        this.inputItem = inputItem;
        this.inputFluid = inputFluid;
        this.inputEnergy = inputEnergy;
        this.fuelTicks = fuelTicks;
    }

    public ResourceLocation getColonyBlock() {
        return colonyBlock;
    }

    public ResourceLocation getInputBlock() {
        return inputBlock;
    }

    public Ingredient getInputItem() {
        return inputItem;
    }

    public FluidStack getInputFluid() {
        return inputFluid;
    }

    public long getInputEnergy() {
        return inputEnergy;
    }

    public int getFuelTicks() {
        return fuelTicks;
    }

    @Override
    public boolean matches(Container container, Level level) {
        return false;
    }

    @Override
    public ItemStack assemble(Container container, RegistryAccess registryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return ItemStack.EMPTY;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipes.COLONY_GROWTH_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRecipes.COLONY_GROWTH_TYPE.get();
    }

    public static class Serializer implements RecipeSerializer<ColonyGrowthRecipe> {
        @Override
        public ColonyGrowthRecipe fromJson(ResourceLocation recipeId, JsonObject json) {
            ResourceLocation colony = new ResourceLocation(GsonHelper.getAsString(json, "colony"));
            ResourceLocation inputBlock = new ResourceLocation(GsonHelper.getAsString(json, "input_block"));
            
            Ingredient inputItem = json.has("input_item") ? Ingredient.fromJson(json.get("input_item")) : Ingredient.EMPTY;
            
            FluidStack inputFluid = FluidStack.EMPTY;
            if (json.has("input_fluid")) {
                JsonObject fluidJson = GsonHelper.getAsJsonObject(json, "input_fluid");
                String fluidId = GsonHelper.getAsString(fluidJson, "fluid");
                int amount = GsonHelper.getAsInt(fluidJson, "amount", 1000);
                var fluid = ForgeRegistries.FLUIDS.getValue(new ResourceLocation(fluidId));
                if (fluid == null || fluid == net.minecraft.world.level.material.Fluids.EMPTY) {
                    throw new JsonSyntaxException("Unknown fluid '" + fluidId + "'");
                }
                inputFluid = new FluidStack(fluid, amount);
            }
            
            long inputEnergy = GsonHelper.getAsLong(json, "input_energy", 0L);
            int fuelTicks = GsonHelper.getAsInt(json, "fuel_ticks");

            return new ColonyGrowthRecipe(recipeId, colony, inputBlock, inputItem, inputFluid, inputEnergy, fuelTicks);
        }

        @Override
        public @Nullable ColonyGrowthRecipe fromNetwork(ResourceLocation recipeId, FriendlyByteBuf buffer) {
            ResourceLocation colony = buffer.readResourceLocation();
            ResourceLocation inputBlock = buffer.readResourceLocation();
            Ingredient inputItem = Ingredient.fromNetwork(buffer);
            FluidStack inputFluid = buffer.readFluidStack();
            long inputEnergy = buffer.readLong();
            int fuelTicks = buffer.readInt();
            return new ColonyGrowthRecipe(recipeId, colony, inputBlock, inputItem, inputFluid, inputEnergy, fuelTicks);
        }

        @Override
        public void toNetwork(FriendlyByteBuf buffer, ColonyGrowthRecipe recipe) {
            buffer.writeResourceLocation(recipe.colonyBlock);
            buffer.writeResourceLocation(recipe.inputBlock);
            recipe.inputItem.toNetwork(buffer);
            buffer.writeFluidStack(recipe.inputFluid);
            buffer.writeLong(recipe.inputEnergy);
            buffer.writeInt(recipe.fuelTicks);
        }
    }
}
