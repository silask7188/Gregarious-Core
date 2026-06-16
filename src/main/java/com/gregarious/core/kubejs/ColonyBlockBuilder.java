package com.gregarious.core.kubejs;

import com.google.gson.JsonParser;
import com.gregarious.core.block.ColonyBlock;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.Map;

public class ColonyBlockBuilder extends BlockBuilder {

    public static final Map<ResourceLocation, Integer> COLONY_COLORS = new HashMap<>();

    public String foodBlockId = "minecraft:air";
    public String foodId = "minecraft:stick";
    public Integer foodTicks = 200;
    public String tunnelBlockId = "minecraft:air";
    public Integer maxBlocks = 100;
    public Integer tickRate = 40;
    public long energyCapacity = 100000L;
    public long maxInputVoltage = 32L;

    public int baseColorHex = 0x555555;

    public ColonyBlockBuilder(ResourceLocation i) {
        super(i);

        String customBlockstate = """
        {
          "variants": {
            "active=false": { "model": "gregarious:block/colony_base" },
            "active=true":  { "model": "gregarious:block/colony_base" }
          }
        }
        """;
        this.blockstateJson = JsonParser.parseString(customBlockstate).getAsJsonObject();

        this.model("gregarious:block/colony_base");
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

    public ColonyBlockBuilder maxBlocks(Integer max) {
        this.maxBlocks = max;
        return this;
    }

    public ColonyBlockBuilder tickRate(Integer rate) {
        this.tickRate = rate;
        return this;
    }

    public ColonyBlockBuilder energyCapacity(long cap) {
        this.energyCapacity = cap;
        return this;
    }

    public ColonyBlockBuilder maxInputVoltage(long voltage) {
        this.maxInputVoltage = voltage;
        return this;
    }

    public ColonyBlockBuilder baseColor(int hex) {
        this.baseColorHex = hex;
        return this;
    }

    @Override
    public Block createObject() {
        COLONY_COLORS.put(this.id, this.baseColorHex);

        return new ColonyBlock(createProperties(),
                () -> maxBlocks,
                () -> foodBlockId,
                () -> tunnelBlockId,
                () -> foodId,
                () -> foodTicks,
                () -> tickRate,
                () -> energyCapacity,
                () -> maxInputVoltage);
    }
}