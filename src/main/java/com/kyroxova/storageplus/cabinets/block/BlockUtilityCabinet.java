package com.kyroxova.storageplus.cabinets.block;

import com.kyroxova.storageplus.cabinets.CabinetType;
import com.kyroxova.storageplus.cabinets.data.CabinetItemEntry;
import com.kyroxova.storageplus.cabinets.tile.TileEntityAdvancedUtilityCabinet;
import com.kyroxova.storageplus.cabinets.tile.TileEntityUtilityCabinet;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.container.INamedContainerProvider;
import net.minecraft.item.BlockItemUseContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.DirectionProperty;
import net.minecraft.state.StateContainer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.BlockRayTraceResult;
import net.minecraft.world.IBlockReader;
import net.minecraft.world.World;
import net.minecraftforge.fml.network.NetworkHooks;

public class BlockUtilityCabinet extends Block {

    public static final DirectionProperty FACING = HorizontalBlock.FACING;
    private final CabinetType type;

    public BlockUtilityCabinet(CabinetType type) {
        super(AbstractBlock.Properties.of(Material.METAL)
                .strength(type.getHardness(), type.getResistance())
                .sound(SoundType.METAL)
                .requiresCorrectToolForDrops());
        this.type = type;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public CabinetType getType() {
        return type;
    }

    @Override
    public boolean hasTileEntity(BlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(BlockState state, IBlockReader world) {
        if (type.isAdvanced()) {
            return new TileEntityAdvancedUtilityCabinet(this.type);
        } else {
            return new TileEntityUtilityCabinet(this.type);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockItemUseContext context) {
        return this.defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rot) {
        return state.setValue(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirrorIn) {
        return state.rotate(mirrorIn.getRotation(state.getValue(FACING)));
    }

    @Override
    protected void createBlockStateDefinition(StateContainer.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public ActionResultType use(BlockState state, World worldIn, BlockPos pos, PlayerEntity player, Hand handIn, BlockRayTraceResult hit) {
        if (!worldIn.isClientSide) {
            TileEntity te = worldIn.getBlockEntity(pos);
            if (te instanceof TileEntityUtilityCabinet) {
                NetworkHooks.openGui((ServerPlayerEntity) player, (INamedContainerProvider) te, pos);
            }
        }
        return ActionResultType.sidedSuccess(worldIn.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, World worldIn, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            TileEntity te = worldIn.getBlockEntity(pos);
            if (te instanceof TileEntityUtilityCabinet) {
                TileEntityUtilityCabinet cabinet = (TileEntityUtilityCabinet) te;
                for (CabinetItemEntry entry : cabinet.getEntries()) {
                    int count = entry.getCount();
                    int maxStack = entry.getPrototype().getMaxStackSize();
                    while (count > 0) {
                        int drop = Math.min(count, maxStack);
                        ItemStack dropStack = entry.createExtractionStack(drop);
                        InventoryHelper.dropItemStack(worldIn, pos.getX(), pos.getY(), pos.getZ(), dropStack);
                        count -= drop;
                    }
                }
                worldIn.updateNeighbourForOutputSignal(pos, this);
            }
            super.onRemove(state, worldIn, pos, newState, isMoving);
        }
    }
}
