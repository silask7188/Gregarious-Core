package com.gregarious.core.kubejs;

import com.gregarious.core.block.TunnelBlock;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

public class TunnelBlockBuilder extends BlockBuilder {
    public String foodBlockId = "minecraft:air";
    public String tunnelBlockId = "minecraft:air";
    public String nodeBlockId = "minecraft:air";
    public Integer maxDistance = 7;
    public Float bloomChance = .25f;
    public Integer regrowTicks = 20;

    public TunnelBlockBuilder(ResourceLocation i) {
        super(i);
    }

    public TunnelBlockBuilder eatsBlock(String id) {
        this.foodBlockId = id;
        return this;
    }

    public TunnelBlockBuilder spreadsTunnel(String id) {
        this.tunnelBlockId = id;
        return this;
    }

    public TunnelBlockBuilder spreadsNode(String id) {
        this.nodeBlockId = id;
        return this;
    }

    public TunnelBlockBuilder bloomChance(Float chance) {
        this.bloomChance = chance;
        return this;
    }

    public TunnelBlockBuilder regrowTicks(Integer ticks) {
        this.regrowTicks = ticks;
        return this;
    }

    @Override
    public Block createObject() {
        return new TunnelBlock(createProperties(), () -> maxDistance,
                () -> foodBlockId,
                () -> tunnelBlockId, () -> nodeBlockId, () -> bloomChance,
                () -> regrowTicks);
    }
}
