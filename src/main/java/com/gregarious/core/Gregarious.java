package com.gregarious.core;

    import com.gregarious.core.blockentity.ColonyBlockEntity;
    import com.gregarious.core.item.DebugToolItem;
    import com.gregarious.core.registry.ModBlockEntities;
    import net.minecraft.world.item.Item;
    import net.minecraftforge.eventbus.api.IEventBus;
    import net.minecraftforge.fml.common.Mod;
    import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
    import org.apache.logging.log4j.LogManager;
    import org.apache.logging.log4j.Logger;
    import com.gregarious.core.block.ColonyBlock;
    import net.minecraft.world.level.block.Block;
    import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
    import net.minecraftforge.registries.DeferredRegister;
    import net.minecraftforge.registries.ForgeRegistries;
    import net.minecraftforge.registries.RegistryObject;


    @Mod(Gregarious.MOD_ID)
    public class Gregarious {
        public static final String MOD_ID = "gregarious";
        public static final Logger LOGGER = LogManager.getLogger();

        public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

        public static final RegistryObject<Item> DEBUG_TOOL = ITEMS.register("debug_tool",
                () -> new DebugToolItem(new Item.Properties().stacksTo(1))
        );

        public Gregarious() {
            IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

            ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
            ITEMS.register(modEventBus);
            com.gregarious.core.registry.ModRecipes.register(modEventBus);
            modEventBus.addListener(this::commonSetup);
        }

        private void commonSetup(final FMLCommonSetupEvent event) {
            event.enqueueWork(() -> {
                var type = ModBlockEntities.COLONY_TYPE.get();
                type.validBlocks = new java.util.HashSet<>(type.validBlocks);
                for (Block block : ForgeRegistries.BLOCKS) {
                    if (block instanceof ColonyBlock) {
                        type.validBlocks.add(block);
                    }
                }
            });
        }    }
