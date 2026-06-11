package com.gregarious.core.kubejs;

import dev.latvian.mods.kubejs.KubeJSPlugin;
import dev.latvian.mods.kubejs.registry.RegistryInfo;

/**
 * KubeJS Plugin for Gregarious.
 * Registers custom block builders for biological spreading network components.
 */
public class GregariousKubePlugin extends KubeJSPlugin {
    @Override
    public void init() {
        RegistryInfo.BLOCK.addType("gregarious:colony",
                ColonyBlockBuilder.class, ColonyBlockBuilder::new);
        RegistryInfo.BLOCK.addType("gregarious:tunnel",
                TunnelBlockBuilder.class, TunnelBlockBuilder::new);
        RegistryInfo.BLOCK.addType("gregarious:node",
                NodeBlockBuilder.class, NodeBlockBuilder::new);
    }
}
