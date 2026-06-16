package com.gregarious.core.registry;

import com.gregarious.core.Gregarious;
import com.gregarious.core.recipe.ColonyGrowthRecipe;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModRecipes {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Gregarious.MOD_ID);

    public static final DeferredRegister<RecipeType<?>> TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, Gregarious.MOD_ID);

    public static final RegistryObject<RecipeSerializer<ColonyGrowthRecipe>> COLONY_GROWTH_SERIALIZER =
            SERIALIZERS.register("colony_growth", ColonyGrowthRecipe.Serializer::new);

    public static final RegistryObject<RecipeType<ColonyGrowthRecipe>> COLONY_GROWTH_TYPE =
            TYPES.register("colony_growth", () -> new RecipeType<ColonyGrowthRecipe>() {
                @Override
                public String toString() {
                    return "gregarious:colony_growth";
                }
            });

    public static void register(IEventBus eventBus) {
        SERIALIZERS.register(eventBus);
        TYPES.register(eventBus);
    }
}
