package net.ltdiamond.hei.effect;

import net.ltdiamond.hei.work.Element;
import net.ltdiamond.hei.work.LingWork;
import net.ltdiamond.hei.work.School;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * 做功与散灵的「视觉层」。
 *
 * <p>原则：<b>表现只在服务端生成</b>（{@link ServerLevel#sendParticles}），
 * 客户端不参与判定，也就不可能出现「看得见但没生效」。</p>
 *
 * <p>颜色按六大系区分，御灵系再按五行细分；用原版 {@code DUST} 带颜色参数，
 * 不额外注册粒子类型，省掉粒子图集与 provider 注册的一整条链路。</p>
 */
public final class WorkVisuals {

    /** 灵尘的基础大小。 */
    public static final float DUST_SCALE = 1.15F;
    /** 施法时一次喷出的尘量。 */
    public static final int CAST_DUST = 14;

    // 六大系主色
    private static final Vector3f YULING = new Vector3f(0.62F, 0.88F, 1.00F);
    private static final Vector3f SUOYU = new Vector3f(0.95F, 0.82F, 0.45F);
    private static final Vector3f ZAOWU = new Vector3f(0.78F, 0.58F, 1.00F);
    private static final Vector3f SHENGLING = new Vector3f(0.50F, 0.95F, 0.62F);
    private static final Vector3f XINLING = new Vector3f(1.00F, 0.58F, 0.82F);
    private static final Vector3f KONGJIAN = new Vector3f(0.58F, 0.42F, 1.00F);

    // 御灵五行
    private static final Vector3f METAL = new Vector3f(0.86F, 0.90F, 0.96F);
    private static final Vector3f WOOD = new Vector3f(0.45F, 0.86F, 0.42F);
    private static final Vector3f WATER = new Vector3f(0.36F, 0.68F, 1.00F);
    private static final Vector3f FIRE = new Vector3f(1.00F, 0.52F, 0.22F);
    private static final Vector3f EARTH = new Vector3f(0.78F, 0.62F, 0.42F);

    private WorkVisuals() {
    }

    /** 某次做功的主色。未知属性回落到该系的主色。 */
    public static Vector3f colorOf(final School school, final Element element) {
        if (school == School.YULING && element != null) {
            if (element == Element.METAL) {
                return METAL;
            }
            if (element == Element.WOOD) {
                return WOOD;
            }
            if (element == Element.WATER) {
                return WATER;
            }
            if (element == Element.FIRE) {
                return FIRE;
            }
            if (element == Element.EARTH) {
                return EARTH;
            }
        }
        return switch (school) {
            case YULING -> YULING;
            case SUOYU -> SUOYU;
            case ZAOWU -> ZAOWU;
            case SHENGLING -> SHENGLING;
            case XINLING -> XINLING;
            case KONGJIAN -> KONGJIAN;
        };
    }

    /** 做功成功：手前方一小团灵尘 + 几点灵光，飘散方向与视线一致。 */
    public static void cast(final ServerLevel level, final Vec3 eye, final Vec3 look, final LingWork work) {
        final Vector3f color = colorOf(work.school(), work.element());
        final Vec3 at = eye.add(look.scale(0.55D));
        final Vec3 spread = look.scale(0.12D);

        level.sendParticles(new DustParticleOptions(color, DUST_SCALE),
                at.x, at.y, at.z, CAST_DUST,
                0.18D + Math.abs(spread.x), 0.18D + Math.abs(spread.y), 0.18D + Math.abs(spread.z),
                0.02D);
        level.sendParticles(ParticleTypes.END_ROD,
                at.x, at.y, at.z, 3, 0.10D, 0.10D, 0.10D, 0.01D);
    }

    /** 水平圆环：感知脉冲、领域起手都用它。 */
    public static void ring(final ServerLevel level, final Vec3 center, final double radius,
                            final Vector3f color, final int points) {
        final DustParticleOptions dust = new DustParticleOptions(color, DUST_SCALE);
        for (int index = 0; index < points; index++) {
            final double angle = Math.PI * 2.0D * index / points;
            final double x = center.x + Math.cos(angle) * radius;
            final double z = center.z + Math.sin(angle) * radius;
            level.sendParticles(dust, x, center.y, z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
    }

    /** 感知脉冲的视觉：脚下起一圈青白色的涟漪。 */
    public static void perceptionPulse(final ServerLevel level, final Vec3 center, final double radius) {
        ring(level, center, Math.min(radius, 12.0D), YULING, 28);
        ring(level, center.add(0.0D, 0.4D, 0.0D), Math.min(radius, 12.0D) * 0.6D, YULING, 18);
    }

    /** 散灵：以死者为中心的一圈该属性色尘埃，配上该元素的专属粒子。 */
    public static void scatter(final ServerLevel level, final Vec3 center, final int radius, final Element element) {
        final Vector3f color = colorOf(School.YULING, element);
        final DustParticleOptions dust = new DustParticleOptions(color, 1.4F);

        // 地面一圈，范围与散灵影响半径挂钩（但视觉上压到 24 格以内，免得刷屏）
        final double visualRadius = Math.min(24.0D, Math.max(6.0D, radius * 0.5D));
        ring(level, center, visualRadius, color, 40);

        // 向上升腾的灵尘
        level.sendParticles(dust, center.x, center.y + 0.6D, center.z,
                (int) Math.min(60, 20 + visualRadius * 2.0D),
                0.6D, 1.4D, 0.6D, 0.05D);

        if (element == Element.WOOD) {
            level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR,
                    center.x, center.y + 1.0D, center.z, 30, 1.2D, 1.0D, 1.2D, 0.02D);
        } else if (element == Element.WATER) {
            level.sendParticles(ParticleTypes.SNOWFLAKE,
                    center.x, center.y + 1.5D, center.z, 40, 2.0D, 1.0D, 2.0D, 0.01D);
        } else if (element == Element.FIRE) {
            level.sendParticles(ParticleTypes.FLAME,
                    center.x, center.y + 0.8D, center.z, 30, 1.2D, 0.6D, 1.2D, 0.03D);
        } else if (element == Element.METAL) {
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK,
                    center.x, center.y + 0.8D, center.z, 26, 1.0D, 0.8D, 1.0D, 0.05D);
        } else if (element == Element.EARTH) {
            level.sendParticles(ParticleTypes.CRIT,
                    center.x, center.y + 0.4D, center.z, 26, 1.4D, 0.4D, 1.4D, 0.06D);
        }
        // 灵质空间的喇叭口：紫色漩涡
        level.sendParticles(ParticleTypes.WITCH,
                center.x, center.y + 1.0D, center.z, 12, 0.8D, 0.8D, 0.8D, 0.02D);
        level.sendParticles(ParticleTypes.END_ROD,
                center.x, center.y + 2.0D, center.z, 10, 0.5D, 0.8D, 0.5D, 0.02D);
    }

    /** 传送落点：一圈紫色灵环 + 上升的末地烛。 */
    public static void teleport(final ServerLevel level, final Vec3 from, final Vec3 to) {
        final Vector3f color = KONGJIAN;
        ring(level, from, 1.2D, color, 16);
        ring(level, to, 1.2D, color, 16);
        level.sendParticles(new DustParticleOptions(color, 1.3F), to.x, to.y + 0.8D, to.z,
                20, 0.35D, 0.8D, 0.35D, 0.03D);
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 0.8D, to.z,
                12, 0.3D, 0.8D, 0.3D, 0.02D);
    }
}
