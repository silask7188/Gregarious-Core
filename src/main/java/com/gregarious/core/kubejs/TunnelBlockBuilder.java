package com.gregarious.core.kubejs;

import com.gregarious.core.block.TunnelBlock;
import com.google.gson.JsonParser;
import dev.latvian.mods.kubejs.block.BlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

import java.util.HashMap;
import java.util.Map;

public class TunnelBlockBuilder extends BlockBuilder {

    public static final Map<ResourceLocation, TunnelColors> COLOR_CONFIGS = new HashMap<>();

    public String foodBlockId = "minecraft:air";
    public String tunnelBlockId = "minecraft:air";
    public Integer maxDistance = 7;
    public Float bloomChance = .25f;
    public Integer regrowTicks = 20;
    public Integer tickRate = 40;
    public Integer neighborLimit = 1;
    public Float branchingChance = 0.15f;
    public int baseColorHex = 0x555555;
    public int bloomColorHex = 0xFFFFFF;
    public final java.util.List<BloomDrop> bloomDrops = new java.util.ArrayList<>();

    public TunnelBlockBuilder(ResourceLocation i) {
        super(i);

        String customBlockState = """
        {
          "variants": {
            "bloom=false,can_regen=false": { "model": "gregarious:block/tunnel_base" },
            "bloom=false,can_regen=true":  { "model": "gregarious:block/tunnel_with_bloom" },
            "bloom=true,can_regen=false":  { "model": "gregarious:block/tunnel_with_bloom" },
            "bloom=true,can_regen=true":   { "model": "gregarious:block/tunnel_with_bloom" }
          }
        }
        """;
        this.blockstateJson =
                JsonParser.parseString(customBlockState).getAsJsonObject();

        this.model("gregarious:block/tunnel_base");
    }

    public TunnelBlockBuilder eatsBlock(String id) {
        this.foodBlockId = id;
        return this;
    }

    public TunnelBlockBuilder spreadsTunnel(String id) {
        this.tunnelBlockId = id;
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

    public TunnelBlockBuilder tickRate(Integer rate) {
        this.tickRate = rate;
        return this;
    }

    public TunnelBlockBuilder neighborLimit(Integer limit) {
        this.neighborLimit = limit;
        return this;
    }

    public TunnelBlockBuilder branchingChance(Float chance) {
        this.branchingChance = chance;
        return this;
    }

    public TunnelBlockBuilder baseColor(int hex) {
        this.baseColorHex = hex;
        return this;
    }

    public TunnelBlockBuilder bloomColor(int hex) {
        this.bloomColorHex = hex;
        return this;
    }

    public TunnelBlockBuilder bloomDrop(String id) {
        return bloomDrop(id, 1.0);
    }

    public TunnelBlockBuilder bloomDrop(String id, double chance) {
        return bloomDrop(id, chance, 1, 1);
    }

    public TunnelBlockBuilder bloomDrop(String id, double chance, int minCount, int maxCount) {
        this.bloomDrops.add(new BloomDrop(id, chance, minCount, maxCount));
        return this;
    }

    @Override
    public Block createObject() {
        COLOR_CONFIGS.put(this.id, new TunnelColors(this.baseColorHex, this.bloomColorHex));
        return new TunnelBlock(createProperties(),
                () -> foodBlockId,
                () -> tunnelBlockId,
                () -> bloomChance,
                () -> regrowTicks,
                () -> tickRate,
                () -> neighborLimit,
                () -> branchingChance,
                () -> bloomDrops);
    }

    public static class TunnelColors {
        public final int baseColor;
        public final int bloomColor;
        public TunnelColors(int base, int bloom) {
            this.baseColor = base;
            this.bloomColor = bloom;
        }
    }

    public record BloomDrop(String itemId, double chance, int minCount, int maxCount) {}
}