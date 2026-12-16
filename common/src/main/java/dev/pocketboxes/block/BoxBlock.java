package dev.pocketboxes.block;

import dev.pocketboxes.PocketBoxes;
import dev.pocketboxes.world.Travel;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class BoxBlock extends PortableBlock {
    public final Tier tier;

    public BoxBlock(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return context.getLevel().dimension() == PocketBoxes.POCKETS ? null : defaultBlockState();
    }

    @Override
    public BoxEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BoxEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(
            Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || level.dimension() == PocketBoxes.POCKETS || type != PocketBoxes.boxType) return null;
        return (world, pos, block, entity) -> ((BoxEntity) entity).keepActive();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer visitor && level.getBlockEntity(pos) instanceof BoxEntity box) {
            Travel.enter(visitor, box);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockEntity(pos) instanceof BoxEntity box) box.detach();
        super.onRemove(state, level, pos, next, moved);
    }
}
