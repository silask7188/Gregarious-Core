package com.gregarious.core.client;

import com.gregarious.core.block.TunnelBlock;
import com.gregarious.core.registry.ModBlocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.awt.Color;

@Mod.EventBusSubscriber(modid = "yourmodid", bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class ClientColorRegistry {

    // Central hex color definitions (Grayscale textures will multiply by these)
    public static final int BASE_NETWORK_COLOR = 0x00FFBB; // Bright Cyan-Green for standard tunnels
    public static final int BLOOM_COLOR = 0xFFCC00;        // Bright Yellow for active blooms

    @SubscribeEvent
    public static void registerBlockColors(RegisterColorHandlersEvent.Block event) {

        event.register((state, level, pos, tintIndex) -> {

            // TINT INDEX 0: The base tunnel texture (base_1.png)
            if (tintIndex == 0) {
                // If the tunnel block is ACTIVE, return a significantly less saturated version
                if (state.hasProperty(TunnelBlock.ACTIVE) && state.getValue(TunnelBlock.ACTIVE)) {
                    return adjustSaturation(BASE_NETWORK_COLOR, 0.35f);
                }
                // Otherwise, keep the tunnel at full vibrant saturation
                else {
                    return BASE_NETWORK_COLOR;
                }
            }

            // TINT INDEX 1: The bloom overlay texture (bloom_1.png)
            if (tintIndex == 1) {
                // If it's currently blooming, display the bright, vivid bloom color
                if (state.hasProperty(TunnelBlock.BLOOM) && state.getValue(TunnelBlock.BLOOM)) {
                    return BLOOM_COLOR;
                }
                // If it can grow a bloom but hasn't yet, show a dark, dormant, desaturated version
                else if (state.hasProperty(TunnelBlock.CAN_REGEN) && state.getValue(TunnelBlock.CAN_REGEN)) {
                    return adjustSaturation(BLOOM_COLOR, 0.15f);
                }
            }

            // Fallback: 0xFFFFFF means no tint modification (renders texture as-is)
            return 0xFFFFFF;

        }, ModBlocks.TUNNEL_BLOCK.get());
    }

    /**
     * Dynamically alters the saturation of an RGB hex integer.
     * * @param hexColor   The input color integer (e.g., 0x00FFBB)
     * @param multiplier Scaling factor for saturation. 0.0f is completely gray, 1.0f is unchanged.
     * @return The altered hex color integer.
     */
    public static int adjustSaturation(int hexColor, float multiplier) {
        int r = (hexColor >> 16) & 0xFF;
        int g = (hexColor >> 8) & 0xFF;
        int b = hexColor & 0xFF;

        // Convert to Hue, Saturation, Brightness
        float[] hsb = Color.RGBtoHSB(r, g, b, null);

        // Scale and safely clamp the saturation between 0.0 and 1.0
        hsb[1] = Math.max(0.0f, Math.min(1.0f, hsb[1] * multiplier));

        // Convert back to RGB hex format, stripping out the alpha channel
        return Color.HSBtoRGB(hsb[0], hsb[1], hsb[2]) & 0xFFFFFF;
    }
}