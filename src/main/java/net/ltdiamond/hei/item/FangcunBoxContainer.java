package net.ltdiamond.hei.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/**
 * 方寸盒的内胆。
 *
 * <p>盒子里是一个「方寸」大小的方形空间，所以用 27 格（与原版大箱子同尺寸）。
 * 内容物直接写进物品自己的 NBT，因此盒子被丢在地上、塞进箱子、跨维度带走都不会掉东西。</p>
 *
 * <p>序列化直接复用 {@link SimpleContainer#fromTag} / {@link SimpleContainer#createTag}，
 * 存的格式与原版箱子完全一致（{@code Items:[{Slot,id,Count}]}），
 * 以后换成真正的自定义 GUI 时不用迁移数据。</p>
 *
 * <p>设计上的取舍：没有另建 {@code MenuType}——用原版 {@code GENERIC_9x3} 的
 * {@code ChestMenu} 就够，省掉一整套自定义 GUI 与网络同步。代价是界面长得像箱子，
 * 以后要做「白色空间」的专属外观再换。</p>
 */
public class FangcunBoxContainer extends SimpleContainer {

    /** 格数：方寸盒 27 格。 */
    public static final int SIZE = 27;
    /** NBT 键名。 */
    public static final String TAG_ITEMS = "Items";

    private final ItemStack box;

    public FangcunBoxContainer(final ItemStack box) {
        super(SIZE);
        this.box = box;
        load();
    }

    @Override
    public void setChanged() {
        super.setChanged();
        save();
    }

    private void load() {
        final CompoundTag tag = this.box.getTag();
        if (tag == null || !tag.contains(TAG_ITEMS, Tag.TAG_LIST)) {
            return;
        }
        this.fromTag(tag.getList(TAG_ITEMS, Tag.TAG_COMPOUND));
    }

    private void save() {
        final ListTag list = this.createTag();
        final CompoundTag tag = this.box.getOrCreateTag();
        if (list.isEmpty()) {
            tag.remove(TAG_ITEMS);
        } else {
            tag.put(TAG_ITEMS, list);
        }
    }
}
