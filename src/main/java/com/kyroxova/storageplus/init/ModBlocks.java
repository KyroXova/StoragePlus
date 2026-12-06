package com.kyroxova.storageplus.init;

import com.kyroxova.storageplus.compartments.CompartmentType;
import com.kyroxova.storageplus.compartments.block.BlockCompartment;
import com.kyroxova.storageplus.compartments.tile.TileEntityCompartment;
import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.block.Block;

public class ModBlocks {

    public static Block COMPARTMENT_WOOD;
    public static Block COMPARTMENT_COPPER;
    public static Block COMPARTMENT_IRON;
    public static Block COMPARTMENT_STEEL;
    public static Block COMPARTMENT_GOLD;
    public static Block COMPARTMENT_DARK_STEEL;
    public static Block COMPARTMENT_DIAMOND;
    public static Block COMPARTMENT_STAINLESS_STEEL;
    public static Block COMPARTMENT_EMERALD;

    public static Block UTILITY_CABINET;
    public static Block UTILITY_CABINET_GOLD;
    public static Block UTILITY_CABINET_DIAMOND;
    public static Block ADVANCED_UTILITY_CABINET;
    public static Block ADVANCED_UTILITY_CABINET_GOLD;
    public static Block ADVANCED_UTILITY_CABINET_DIAMOND;

    public static void init() {
        COMPARTMENT_WOOD = registerBlock(new BlockCompartment(CompartmentType.WOOD), "compartment_wood");
        COMPARTMENT_COPPER = registerBlock(new BlockCompartment(CompartmentType.COPPER), "compartment_copper");
        COMPARTMENT_IRON = registerBlock(new BlockCompartment(CompartmentType.IRON), "compartment_iron");
        COMPARTMENT_STEEL = registerBlock(new BlockCompartment(CompartmentType.STEEL), "compartment_steel");
        COMPARTMENT_GOLD = registerBlock(new BlockCompartment(CompartmentType.GOLD), "compartment_gold");
        COMPARTMENT_DARK_STEEL = registerBlock(new BlockCompartment(CompartmentType.DARK_STEEL), "compartment_darksteel");
        COMPARTMENT_DIAMOND = registerBlock(new BlockCompartment(CompartmentType.DIAMOND), "compartment_diamond");
        COMPARTMENT_STAINLESS_STEEL = registerBlock(new BlockCompartment(CompartmentType.STAINLESS_STEEL), "compartment_stainless_steel");
        COMPARTMENT_EMERALD = registerBlock(new BlockCompartment(CompartmentType.EMERALD), "compartment_emerald");

        UTILITY_CABINET = registerBlock(new com.kyroxova.storageplus.cabinets.block.BlockUtilityCabinet(com.kyroxova.storageplus.cabinets.CabinetType.UTILITY), "utility_cabinet");
        UTILITY_CABINET_GOLD = registerBlock(new com.kyroxova.storageplus.cabinets.block.BlockUtilityCabinet(com.kyroxova.storageplus.cabinets.CabinetType.GOLD_UTILITY), "utility_cabinet_gold");
        UTILITY_CABINET_DIAMOND = registerBlock(new com.kyroxova.storageplus.cabinets.block.BlockUtilityCabinet(com.kyroxova.storageplus.cabinets.CabinetType.DIAMOND_UTILITY), "utility_cabinet_diamond");
        ADVANCED_UTILITY_CABINET = registerBlock(new com.kyroxova.storageplus.cabinets.block.BlockUtilityCabinet(com.kyroxova.storageplus.cabinets.CabinetType.ADVANCED_UTILITY), "advanced_utility_cabinet");
        ADVANCED_UTILITY_CABINET_GOLD = registerBlock(new com.kyroxova.storageplus.cabinets.block.BlockUtilityCabinet(com.kyroxova.storageplus.cabinets.CabinetType.ADVANCED_GOLD_UTILITY), "advanced_utility_cabinet_gold");
        ADVANCED_UTILITY_CABINET_DIAMOND = registerBlock(new com.kyroxova.storageplus.cabinets.block.BlockUtilityCabinet(com.kyroxova.storageplus.cabinets.CabinetType.ADVANCED_DIAMOND_UTILITY), "advanced_utility_cabinet_diamond");

        GameRegistry.registerTileEntity(TileEntityCompartment.class, "storageplus_compartment");
        GameRegistry.registerTileEntity(com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet.class, "storageplus_utility_cabinet");
        GameRegistry.registerTileEntity(com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet.class, "storageplus_advanced_utility_cabinet");
    }

    private static Block registerBlock(Block block, String name) {
        GameRegistry.registerBlock(block, name);
        return block;
    }
}
