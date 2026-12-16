package dev.pocketboxes.block;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.transfer.Port;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class OutletBlock extends PortableBlock {
    public final Port.Kind kind;

    public OutletBlock(Port.Kind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos support = context.getClickedPos().relative(context.getClickedFace().getOpposite());
        if (level.dimension() != PocketBoxes.POCKETS || !level.getBlockState(support).is(PocketBoxes.hardWall)) return null;
        return defaultBlockState();
    }

    @Override
    public OutletEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OutletEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || level.dimension() != PocketBoxes.POCKETS || type != PocketBoxes.outletType) return null;
        return (world, pos, block, entity) -> ((OutletEntity) entity).tick();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof OutletEntity outlet) {
            Direction face = outlet.cycle();
            player.displayClientMessage(Component.translatable("message.pocketboxes.output",
                    Component.translatable("direction.pocketboxes." + face.getName())), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
