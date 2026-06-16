package com.gregarious.core.compat.jei;

import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class ColonyRecipeCategory implements IRecipeCategory<ColonyRecipe> {
    public static final ResourceLocation UID = new ResourceLocation("gregarious:colony");
    public static final RecipeType<ColonyRecipe> TYPE = new RecipeType<>(UID, ColonyRecipe.class);

    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable slotDrawable;

    public ColonyRecipeCategory(IGuiHelper helper, ItemStack colonyIcon) {
        this.background = helper.createBlankDrawable(160, 90);
        this.icon = helper.createDrawableIngredient(VanillaTypes.ITEM_STACK, colonyIcon);
        this.slotDrawable = helper.getSlotDrawable();
    }

    @Override
    public RecipeType<ColonyRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.literal("Bacterial Growth");
    }

    @Override
    public IDrawable getBackground() {
        return background;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ColonyRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.CATALYST, 10+1, 20+1)
                .addItemStack(recipe.colonyItem());
        builder.addSlot(RecipeIngredientRole.INPUT, 32+1, 20+1)
                .addItemStack(recipe.foodItem());
        builder.addSlot(RecipeIngredientRole.CATALYST, 70+1, 20+1)
                .addItemStack(recipe.tunnelItem());
        builder.addSlot(RecipeIngredientRole.INPUT, 92+1, 20+1)
                .addItemStack(recipe.foodBlockItem());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 130+1, 20+1)
                .addItemStacks(recipe.dropItems());
    }

    @Override
    public void draw(ColonyRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics guiGraphics, double mouseX, double mouseY) {
        slotDrawable.draw(guiGraphics, 10, 20);
        slotDrawable.draw(guiGraphics, 32, 20);
        slotDrawable.draw(guiGraphics, 70, 20);
        slotDrawable.draw(guiGraphics, 92, 20);
        slotDrawable.draw(guiGraphics, 130, 20);

        Font font = Minecraft.getInstance().font;
        
        guiGraphics.drawString(font, "Colony", 12, 5, 0x444444, false);
        guiGraphics.drawString(font, "Tunnel", 72, 5, 0x444444, false);
        guiGraphics.drawString(font, "Drops", 128, 5, 0x444444, false);
        
        guiGraphics.drawString(font, "->", 56, 24, 0x888888, false);
        guiGraphics.drawString(font, "->", 116, 24, 0x888888, false);

        guiGraphics.drawString(font, "Max Network Size: " + recipe.maxBlocks() + " blocks", 10, 42, 0x444444, false);
        
        int yOffset = 52;
        if (!recipe.inputFluid().isEmpty()) {
            guiGraphics.drawString(font, "Fluid: " + recipe.inputFluid().getAmount() + "mB " + recipe.inputFluid().getDisplayName().getString(), 10, yOffset, 0x0055AA, false);
            yOffset += 10;
        }
        if (recipe.inputEnergy() > 0) {
            guiGraphics.drawString(font, "Energy: " + recipe.inputEnergy() + " EU", 10, yOffset, 0xC86400, false);
            yOffset += 10;
        }
        guiGraphics.drawString(font, "Provides: +" + recipe.fuelTicks() + " fuel ticks", 10, yOffset, 0x008800, false);
    }
}
