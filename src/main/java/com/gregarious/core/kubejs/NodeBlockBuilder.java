package com.gregarious.core.kubejs;

import com.gregarious.core.block.NodeBlock;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public class NodeBlockBuilder extends BlockBuilder {
    public String foodBlockId = "minecraft:air";
    public String tunnelBlockId = "minecraft:air";
    public Integer maxDistance = 7;

    public NodeBlockBuilder(ResourceLocation i) {
        super(i);
    }

    public NodeBlockBuilder eatsBlock(String id) {
        this.foodBlockId = id;
        return this;
    }

    public NodeBlockBuilder spreadsTunnel(String id) {
        this.tunnelBlockId = id;
        return this;
    }

    @Override
    public Block createObject() {
        return new NodeBlock(createProperties(),
                () -> maxDistance,
                () -> foodBlockId,
                () -> tunnelBlockId);
    }
}
