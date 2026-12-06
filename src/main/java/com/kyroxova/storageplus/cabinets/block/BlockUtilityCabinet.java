package com.kyroxova.storageplus.cabinets.block;

import com.kyroxova.storageplus.StoragePlus;
import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import com.kyroxova.storageplus.creativetab.ModCreativeTab;
import com.kyroxova.storageplus.handler.GuiHandler;
import com.kyroxova.storageplus.reference.Reference;
import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

public class BlockUtilityCabinet extends Block {

    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    private final CabinetType type;

    public BlockUtilityCabinet(CabinetType type) {
        super(Material.IRON);
        this.type = type;

        this.setDefaultState(this.blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        this.setTranslationKey(Reference.MOD_ID + "." + type.getRegistryName());
        this.setRegistryName(type.getRegistryName());
        this.setHardness(type.getHardness());
        this.setResistance(type.getResistance());
        this.setSoundType(SoundType.METAL);
        this.setCreativeTab(ModCreativeTab.TAB_STORAGE_PLUS);
    }

    public CabinetType getType() {
        return type;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        if (type.isAdvanced()) {
            return new TileEntityAdvancedUtilityCabinet(this.type);
        } else {
            return new TileEntityUtilityCabinet(this.type);
        }
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn, EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (!worldIn.isRemote) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof TileEntityUtilityCabinet) {
                playerIn.openGui(StoragePlus.instance, GuiHandler.GUI_CABINET, worldIn, pos.getX(), pos.getY(), pos.getZ());
            }
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        worldIn.setBlockState(pos, state.withProperty(FACING, placer.getHorizontalFacing().getOpposite()), 2);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        TileEntity te = worldIn.getTileEntity(pos);
        if (te instanceof TileEntityUtilityCabinet) {
            TileEntityUtilityCabinet cabinet = (TileEntityUtilityCabinet) te;
            for (CabinetItemEntry entry : cabinet.getEntries()) {
                int count = entry.getCount();
                int maxStack = entry.getPrototype().getMaxStackSize();
                while (count > 0) {
                    int drop = Math.min(count, maxStack);
                    ItemStack dropStack = entry.createExtractionStack(drop);
                    InventoryHelper.spawnItemStack(worldIn, pos.getX(), pos.getY(), pos.getZ(), dropStack);
                    count -= drop;
                }
            }
            worldIn.updateComparatorOutputLevel(pos, this);
        }
        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        EnumFacing facing = EnumFacing.byHorizontalIndex(meta & 3);
        return this.getDefaultState().withProperty(FACING, facing);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }
}
