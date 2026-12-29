package com.example.seasons.heat;

import com.example.seasons.SeasonsMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModContent {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, SeasonsMod.ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, SeasonsMod.ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, SeasonsMod.ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, SeasonsMod.ID);

    public static final RegistryObject<Block> STOVE = BLOCKS.register("stove", () -> new StoveBlock(
            BlockBehaviour.Properties.copy(Blocks.COBBLESTONE)
                    .lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 13 : 0)));
    public static final RegistryObject<Block> CHIMNEY = BLOCKS.register("chimney", () -> new ChimneyBlock(
            BlockBehaviour.Properties.copy(Blocks.COBBLESTONE).noOcclusion()));

    public static final RegistryObject<Item> STOVE_ITEM =
            ITEMS.register("stove", () -> new BlockItem(STOVE.get(), new Item.Properties()));
    public static final RegistryObject<Item> CHIMNEY_ITEM =
            ITEMS.register("chimney", () -> new BlockItem(CHIMNEY.get(), new Item.Properties()));

    public static final RegistryObject<BlockEntityType<StoveBlockEntity>> STOVE_ENTITY = ENTITIES.register("stove",
            () -> BlockEntityType.Builder.of(StoveBlockEntity::new, STOVE.get()).build(null));

    public static final RegistryObject<SimpleParticleType> LEAF =
            PARTICLES.register("leaf", () -> new SimpleParticleType(false));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
                e.accept(STOVE_ITEM);
                e.accept(CHIMNEY_ITEM);
            }
        });
    }
}
