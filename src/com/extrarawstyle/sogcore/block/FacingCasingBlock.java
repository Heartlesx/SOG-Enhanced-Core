package com.extrarawstyle.sogcore.block;

import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;

/**
 * Pure static casing block with horizontal facing: no block entity, energy or tick logic.
 * Model north face is the front (FACING direction).
 */
public final class FacingCasingBlock extends HorizontalDirectionalBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.f_54117_;

    public FacingCasingBlock() {
        super(BlockBehaviour.Properties.m_284310_()
                .m_60913_(5.0F, 6.0F));
    }

    @Override
    protected void m_7926_(StateDefinition.Builder<Block, BlockState> builder) {
        builder.m_61104_(FACING);
    }

    @Override
    public BlockState m_5573_(BlockPlaceContext context) {
        return m_49966_().m_61124_(FACING, context.m_8125_().m_122424_());
    }
}
