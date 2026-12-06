package com.kyroxova.storageplus.cabinets.block;

import com.kyroxova.storageplus.StoragePlus;
import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import com.kyroxova.storageplus.creativetab.ModCreativeTab;
import com.kyroxova.storageplus.handler.GuiHandler;
import com.kyroxova.storageplus.reference.Reference;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class BlockUtilityCabinet extends BlockContainer {

    private final CabinetType type;

    @SideOnly(Side.CLIENT)
    private IIcon iconFront;
    @SideOnly(Side.CLIENT)
    private IIcon iconSide;

    public BlockUtilityCabinet(CabinetType type) {
        super(Material.iron);
        this.type = type;

        this.setBlockName(Reference.MOD_ID + "." + type.getRegistryName());
        this.setHardness(type.getHardness());
        this.setResistance(type.getResistance());
        this.setStepSound(soundTypeMetal);
        this.setCreativeTab(ModCreativeTab.TAB_STORAGE_PLUS);
    }

    public CabinetType getType() {
        return type;
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        if (type.isAdvanced()) {
            return new TileEntityAdvancedUtilityCabinet(this.type);
        } else {
            return new TileEntityUtilityCabinet(this.type);
        }
    }

    @SideOnly(Side.CLIENT)
    @Override
    public void registerBlockIcons(IIconRegister register) {
        this.iconFront = register.registerIcon(Reference.MOD_ID + ":cabinets/" + type.getRegistryName() + "_front");
        this.iconSide = register.registerIcon(Reference.MOD_ID + ":cabinets/" + type.getRegistryName() + "_side");
    }

    @SideOnly(Side.CLIENT)
    @Override
    public IIcon getIcon(int side, int meta) {
        if (meta == 0 && side == 3) {
            return this.iconFront;
        }
        return side == meta ? this.iconFront : this.iconSide;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int l = MathHelper.floor_double((double)(placer.rotationYaw * 4.0F / 360.0F) + 0.5D) & 3;
        if (l == 0) world.setBlockMetadataWithNotify(x, y, z, 2, 2);
        if (l == 1) world.setBlockMetadataWithNotify(x, y, z, 5, 2);
        if (l == 2) world.setBlockMetadataWithNotify(x, y, z, 3, 2);
        if (l == 3) world.setBlockMetadataWithNotify(x, y, z, 4, 2);
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int side, float hitX, float hitY, float hitZ) {
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileEntityUtilityCabinet) {
                player.openGui(StoragePlus.instance, GuiHandler.GUI_CABINET, world, x, y, z);
            }
        }
        return true;
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, net.minecraft.block.Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityUtilityCabinet) {
            TileEntityUtilityCabinet cabinet = (TileEntityUtilityCabinet) te;
            for (CabinetItemEntry entry : cabinet.getEntries()) {
                int count = entry.getCount();
                int maxStack = entry.getPrototype().getMaxStackSize();
                while (count > 0) {
                    int drop = Math.min(count, maxStack);
                    ItemStack dropStack = entry.createExtractionStack(drop);
                    if (dropStack != null) {
                        float rx = world.rand.nextFloat() * 0.8F + 0.1F;
                        float ry = world.rand.nextFloat() * 0.8F + 0.1F;
                        float rz = world.rand.nextFloat() * 0.8F + 0.1F;
                        EntityItem entityItem = new EntityItem(world, x + rx, y + ry, z + rz, dropStack);
                        world.spawnEntityInWorld(entityItem);
                    }
                    count -= drop;
                }
            }
            world.func_147453_f(x, y, z, block);
        }
        super.breakBlock(world, x, y, z, block, meta);
    }
}
