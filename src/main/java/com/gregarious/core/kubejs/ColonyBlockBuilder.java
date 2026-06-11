package com.gregarious.core.kubejs;

import com.gregarious.core.block.ColonyBlock;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public class ColonyBlockBuilder extends BlockBuilder {
    public String foodBlockId = "minecraft:air";
    public String foodId = "minecraft:stick";
    public Integer foodTicks = 200;
    public String tunnelBlockId = "minecraft:air";

    public ColonyBlockBuilder(ResourceLocation i) {
        super(i);
    }

    public ColonyBlockBuilder eatsBlock(String id) {
        this.foodBlockId = id;
        return this;
    }

    public ColonyBlockBuilder eatsItem(String id, int t) {
        this.foodId = id;
        this.foodTicks = t;
        return this;
    }

    public ColonyBlockBuilder spreadsTunnel(String id) {
        this.tunnelBlockId = id;
        return this;
    }

    @Override
    public Block createObject() {
        return new ColonyBlock(createProperties(), () -> foodBlockId,
                () -> tunnelBlockId, () -> foodId, () -> foodTicks);
    }
}
