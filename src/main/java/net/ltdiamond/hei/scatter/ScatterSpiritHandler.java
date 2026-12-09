package net.ltdiamond.hei.scatter;

import net.ltdiamond.hei.HeiMod;
import net.ltdiamond.hei.config.HeiSettings;
import net.ltdiamond.hei.effect.WorkVisuals;
import net.ltdiamond.hei.ling.ILing;
import net.ltdiamond.hei.ling.LingCapability;
import net.ltdiamond.hei.ling.Race;
import net.ltdiamond.hei.work.Element;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 散灵：妖精的死亡。
 *
 * <p>原作：妖精的死亡叫「散灵」，灵归还天地，并在死亡处留下痕迹。
 * 不同御灵系的妖精散灵现象不同——木系化树、水系降雪，其余各有对应；
 * 空间系妖精则会把灵质空间留下来，成为无主空间。</p>
 *
 * <p>仅妖精生效；人类觉醒者默认不触发（配置可开）。</p>
 */
@Mod.EventBusSubscriber(modid = HeiMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ScatterSpiritHandler {

    private ScatterSpiritHandler() {
    }

    @SubscribeEvent
    public static void onDeath(final LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (!HeiSettings.scatterEnabled(level)) {
            return;
        }

        final ILing ling = player.getCapability(LingCapability.LING).orElse(null);
        if (ling == null) {
            return;
        }
        if (ling.getRace() != Race.YAOLING && !HeiSettings.deathTreeForHumans(level)) {
            return;
        }

        // 空间系：灵质空间保留，成为无主空间
        if (ling.hasSpaceAffinity()) {
            MasterlessSpaceData.get(level).add(
                    player.getUUID(),
                    ling.getRadius(),
                    player.blockPosition(),
                    level.getGameTime()
            );
            return;
        }

        // 未设定主属性的妖精按木系处理：化树是设定里最「默认」的散灵形态
        final Element element = ling.getElement() == null ? Element.WOOD : ling.getElement();
        final int radius = ScatterEffects.radiusOf(ling.getRadius());

        switch (element) {
            case WOOD -> TreePlanter.plant(level, player.blockPosition(), TreeTier.of(ling.getRadius()));
            case WATER -> ScatterEffects.snow(level, player.blockPosition(), radius);
            case FIRE -> ScatterEffects.scorch(level, player.blockPosition(), radius);
            case METAL -> ScatterEffects.metal(level, player.blockPosition(), radius);
            case EARTH -> ScatterEffects.earth(level, player.blockPosition(), radius);
        }

        WorkVisuals.scatter(level, player.position(), radius, element);
    }
}
