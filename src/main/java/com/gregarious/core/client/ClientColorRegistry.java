package com.gregarious.core.client;

import com.gregarious.core.block.ColonyBlock;
import com.gregarious.core.block.TunnelBlock;
import com.gregarious.core.kubejs.ColonyBlockBuilder;
import com.gregarious.core.kubejs.TunnelBlockBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Map;

@Mod.EventBusSubscriber(modid = "gregarious", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientColorRegistry {

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {

        for (Map.Entry<ResourceLocation, TunnelBlockBuilder.TunnelColors> entry : TunnelBlockBuilder.COLOR_CONFIGS.entrySet()) {
            Block kubejsBlock = ForgeRegistries.BLOCKS.getValue(entry.getKey());
            if (kubejsBlock != null) {
                TunnelBlockBuilder.TunnelColors colors = entry.getValue();
                event.register((state, view, pos, tintIndex) -> {
                    if (tintIndex == 0) {
                        if (state.hasProperty(TunnelBlock.ACTIVE) && state.getValue(TunnelBlock.ACTIVE)) {
                            return colors.baseColor | 0xFF000000;
                        }
                        return adjustSaturation(colors.baseColor | 0xFF000000, 0.35f);
                    }
                    if (tintIndex == 1) {
                        if (state.hasProperty(TunnelBlock.BLOOM) && state.getValue(TunnelBlock.BLOOM)) {
                            return colors.bloomColor | 0xFF000000;
                        }
                        if (state.hasProperty(TunnelBlock.CAN_REGEN) && state.getValue(TunnelBlock.CAN_REGEN)) {
                            int desaturated = adjustSaturation(colors.bloomColor | 0xFF000000, 0.2f);
                            return darken(desaturated | 0xFF000000, 0.3f);
                        }
                    }
                    return 0xFFFFFFFF;
                }, kubejsBlock);
            }
        }

        for (Map.Entry<ResourceLocation, Integer> entry : ColonyBlockBuilder.COLONY_COLORS.entrySet()) {
            Block kubejsBlock = ForgeRegistries.BLOCKS.getValue(entry.getKey());
            if (kubejsBlock != null) {
                int baseColor = entry.getValue();
                event.register((state, view, pos, tintIndex) -> {
                    if (tintIndex == 0) {
                        if (state.hasProperty(ColonyBlock.ACTIVE) && state.getValue(ColonyBlock.ACTIVE)) {
                            return baseColor | 0xFF000000;
                        }
                        return adjustSaturation(baseColor | 0xFF000000, 0.35f);
                    }
                    return 0xFFFFFFFF;
                }, kubejsBlock);
            }
        }
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        for (Map.Entry<ResourceLocation, TunnelBlockBuilder.TunnelColors> entry : TunnelBlockBuilder.COLOR_CONFIGS.entrySet()) {
            Block kubejsBlock = ForgeRegistries.BLOCKS.getValue(entry.getKey());
            if (kubejsBlock != null) {
                TunnelBlockBuilder.TunnelColors colors = entry.getValue();
                event.register((stack, tintIndex) -> {
                    if (tintIndex == 0) return adjustSaturation(colors.baseColor | 0xFF000000, 0.35f);
                    return 0xFFFFFFFF;
                }, kubejsBlock.asItem());
            }
        }

        for (Map.Entry<ResourceLocation, Integer> entry : ColonyBlockBuilder.COLONY_COLORS.entrySet()) {
            Block kubejsBlock = ForgeRegistries.BLOCKS.getValue(entry.getKey());
            if (kubejsBlock != null) {
                int baseColor = entry.getValue();
                event.register((stack, tintIndex) -> {
                    if (tintIndex == 0) return adjustSaturation(baseColor | 0xFF000000, 0.35f);
                    return 0xFFFFFFFF;
                }, kubejsBlock.asItem());
            }
        }
    }

    private static int adjustSaturation(int argb, float factor) {
        int a = (argb >> 24) & 0xFF;
        if (a == 0) a = 0xFF;
        int r = (argb >> 16) & 0xFF;
        int g = (argb >> 8) & 0xFF;
        int b = argb & 0xFF;

        int gray = (int) (0.299 * r + 0.587 * g + 0.114 * b);

        r = (int) (gray + factor * (r - gray));
        g = (int) (gray + factor * (g - gray));
        b = (int) (gray + factor * (b - gray));

        return (a << 24) | (clamp(r) << 16) | (clamp(g) << 8) | clamp(b);
    }

    private static int darken(int argb, float factor) {
        int a = (argb >> 24) & 0xFF;
        if (a == 0) a = 0xFF;
        int r = (int) (((argb >> 16) & 0xFF) * factor);
        int g = (int) (((argb >> 8) & 0xFF) * factor);
        int b = (int) ((argb & 0xFF) * factor);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private static int clamp(int val) {
        return Math.max(0, Math.min(255, val));
    }
}