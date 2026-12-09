package net.ltdiamond.hei.client;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 客户端持有的「可用做功列表」，由服务端在登录时下发。
 */
@OnlyIn(Dist.CLIENT)
public final class ClientWorkList {

    private static List<ResourceLocation> works = List.of();

    private ClientWorkList() {
    }

    public static void apply(final List<ResourceLocation> ids) {
        works = List.copyOf(new ArrayList<>(ids));
    }

    public static List<ResourceLocation> works() {
        return Collections.unmodifiableList(works);
    }
}
