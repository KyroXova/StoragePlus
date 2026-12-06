package com.kyroxova.storageplus.init;

import com.kyroxova.storageplus.compartments.tile.TileEntityCompartment;
import net.minecraft.tileentity.TileEntityType;
import net.minecraftforge.fml.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public class ModTileEntities {

    public static final DeferredRegister<TileEntityType<?>> TILE_ENTITIES = DeferredRegister.create(ForgeRegistries.TILE_ENTITIES, "storageplus");

    public static final RegistryObject<TileEntityType<TileEntityCompartment>> COMPARTMENT = TILE_ENTITIES.register(
            "compartment",
            () -> TileEntityType.Builder.of(
                    TileEntityCompartment::new,
                    ModBlocks.COMPARTMENT_WOOD.get(),
                    ModBlocks.COMPARTMENT_COPPER.get(),
                    ModBlocks.COMPARTMENT_IRON.get(),
                    ModBlocks.COMPARTMENT_STEEL.get(),
                    ModBlocks.COMPARTMENT_GOLD.get(),
                    ModBlocks.COMPARTMENT_DARK_STEEL.get(),
                    ModBlocks.COMPARTMENT_DIAMOND.get(),
                    ModBlocks.COMPARTMENT_STAINLESS_STEEL.get(),
                    ModBlocks.COMPARTMENT_EMERALD.get()
            ).build(null)
    );

    public static final RegistryObject<TileEntityType<com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet>> UTILITY_CABINET = TILE_ENTITIES.register(
            "utility_cabinet",
            () -> TileEntityType.Builder.of(
                    com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet::new,
                    ModBlocks.UTILITY_CABINET.get(),
                    ModBlocks.UTILITY_CABINET_GOLD.get(),
                    ModBlocks.UTILITY_CABINET_DIAMOND.get()
            ).build(null)
    );

    public static final RegistryObject<TileEntityType<com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet>> ADVANCED_UTILITY_CABINET = TILE_ENTITIES.register(
            "advanced_utility_cabinet",
            () -> TileEntityType.Builder.of(
                    com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet::new,
                    ModBlocks.ADVANCED_UTILITY_CABINET.get(),
                    ModBlocks.ADVANCED_UTILITY_CABINET_GOLD.get(),
                    ModBlocks.ADVANCED_UTILITY_CABINET_DIAMOND.get()
            ).build(null)
    );
}
