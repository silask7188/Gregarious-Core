    package com.gregarious.core;

    import com.gregarious.core.blockentity.ColonyBlockEntity;
    import net.minecraftforge.eventbus.api.IEventBus;
    import net.minecraftforge.fml.common.Mod;
    import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
    import org.apache.logging.log4j.LogManager;
    import org.apache.logging.log4j.Logger;
    import com.gregarious.core.block.ColonyBlock;
    import net.minecraft.world.level.block.Block;
    import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
    import net.minecraftforge.registries.ForgeRegistries;


    @Mod(Gregarious.MOD_ID)
    public class Gregarious {
        public static final String MOD_ID = "gregarious";
        public static final Logger LOGGER = LogManager.getLogger();

        public Gregarious() {
            IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

            ColonyBlockEntity.BLOCK_ENTITIES.register(modEventBus);
            modEventBus.addListener(this::commonSetup);
        }

        private void commonSetup(final FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                var type = ColonyBlockEntity.COLONY_TYPE.get();
                type.validBlocks = new java.util.HashSet<>(type.validBlocks);
                for (Block block : ForgeRegistries.BLOCKS) {
                    if (block instanceof ColonyBlock) {
                        type.validBlocks.add(block);
                    }
                }
            });
        }    }
