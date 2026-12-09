package net.ltdiamond.hei.block;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 通用灵植方块。
 *
 * <p>P1 的所有草本、花卉都先用它：可以种在土/耕地，可被踩踏破坏，无碰撞。
 * 后续需要生长、采集条件、特殊效果的种类，再各自继承出子类。</p>
 */
public class HeiPlantBlock extends BushBlock {

    public HeiPlantBlock(final Properties properties) {
        super(properties);
    }

    @Override
    protected boolean mayPlaceOn(final BlockState state, final BlockGetter level, final BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.is(Blocks.FARMLAND);
    }
}
