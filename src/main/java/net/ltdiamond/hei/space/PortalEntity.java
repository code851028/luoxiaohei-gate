package net.ltdiamond.hei.space;

import net.ltdiamond.hei.registry.ModEntities;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 传送门（issue #2）。
 *
 * <p>圆形实体传送门：一对门由「起点」与「终点」组成，也可以只有一扇「单门」
 * （贴在方块表面，出口是方块后面最近的空气）。</p>
 *
 * <p>几种关系：</p>
 * <ul>
 *     <li>{@link #ROLE_START} 起点：进入后去往终点；起点用 G 创建时是单向的；</li>
 *     <li>{@link #ROLE_END} 终点：双向时回到起点，单向时不起作用；</li>
 *     <li>{@link #ROLE_SINGLE} 单门：贴在方块表面的门，出口是预先算好的 {@code exitPos}。</li>
 * </ul>
 *
 * <p><b>接触判定</b>：实体包围盒中心到门面的法向距离 ≤ 1.0 且平面内距离 ≤ 半径 + 0.4。
 * 连续接触达到 {@code portalContactTicks}（默认 10 tick = 0.5 秒）后传送。</p>
 */
public class PortalEntity extends Entity {

    public static final int ROLE_START = 0;
    public static final int ROLE_END = 1;
    public static final int ROLE_SINGLE = 2;

    /** 门面法向距离阈值。 */
    private static final double NORMAL_TOLERANCE = 1.0D;

    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.58F, 0.42F, 1.0F), 1.25F);

    private UUID ownerId;
    private int role = ROLE_START;
    private UUID partnerId;
    private transient PortalEntity partnerCache;
    private boolean bidirectional;
    private Vec3 normal = new Vec3(0.0D, 1.0D, 0.0D);
    private Vec3 exitPos;
    private float radius = 1.2F;
    private int age;
    /** 正在接触的实体：UUID → 连续接触刻数。 */
    private final Map<UUID, Integer> contact = new HashMap<>();

    public PortalEntity(final EntityType<? extends PortalEntity> type, final Level level) {
        super(type, level);
        this.noPhysics = true;
        this.setNoGravity(true);
        this.setInvulnerable(true);
    }

    @Override
    protected void defineSynchedData() {
        // 门的状态只在服务端使用；客户端只负责渲染（粒子由服务端发）
    }

    @Override
    protected void readAdditionalSaveData(final CompoundTag tag) {
        this.ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        this.partnerId = tag.hasUUID("Partner") ? tag.getUUID("Partner") : null;
        this.role = tag.getByte("Role");
        this.bidirectional = tag.getBoolean("Bidirectional");
        this.radius = tag.getFloat("Radius");
        this.normal = new Vec3(tag.getDouble("Nx"), tag.getDouble("Ny"), tag.getDouble("Nz"));
        if (Math.abs(tag.getDouble("Nx")) + Math.abs(tag.getDouble("Ny")) + Math.abs(tag.getDouble("Nz")) < 1.0E-4D) {
            this.normal = new Vec3(0.0D, 1.0D, 0.0D);
        }
        if (tag.contains("ExitX")) {
            this.exitPos = new Vec3(tag.getDouble("ExitX"), tag.getDouble("ExitY"), tag.getDouble("ExitZ"));
        }
    }

    @Override
    protected void addAdditionalSaveData(final CompoundTag tag) {
        if (this.ownerId != null) {
            tag.putUUID("Owner", this.ownerId);
        }
        if (this.partnerId != null) {
            tag.putUUID("Partner", this.partnerId);
        }
        tag.putByte("Role", (byte) this.role);
        tag.putBoolean("Bidirectional", this.bidirectional);
        tag.putFloat("Radius", this.radius);
        tag.putDouble("Nx", this.normal.x);
        tag.putDouble("Ny", this.normal.y);
        tag.putDouble("Nz", this.normal.z);
        if (this.exitPos != null) {
            tag.putDouble("ExitX", this.exitPos.x);
            tag.putDouble("ExitY", this.exitPos.y);
            tag.putDouble("ExitZ", this.exitPos.z);
        }
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return new ClientboundAddEntityPacket(this);
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    // ---- 状态 ----

    public UUID getOwnerId() {
        return this.ownerId;
    }

    public void setOwnerId(final UUID ownerId) {
        this.ownerId = ownerId;
    }

    public int role() {
        return this.role;
    }

    public void setRole(final int role) {
        this.role = role;
    }

    public boolean bidirectional() {
        return this.bidirectional;
    }

    public void setBidirectional(final boolean bidirectional) {
        this.bidirectional = bidirectional;
    }

    public Vec3 portalNormal() {
        return this.normal;
    }

    public void setPortalNormal(final Vec3 normal) {
        if (normal.lengthSqr() > 1.0E-6D) {
            this.normal = normal.normalize();
        }
    }

    public Vec3 exitPos() {
        return this.exitPos;
    }

    public void setExitPos(final Vec3 exitPos) {
        this.exitPos = exitPos;
    }

    public float portalRadius() {
        return this.radius;
    }

    public void setPortalRadius(final float radius) {
        this.radius = radius;
    }

    public UUID partnerId() {
        return this.partnerId;
    }

    public void setPartnerId(final UUID partnerId) {
        this.partnerId = partnerId;
        this.partnerCache = null;
    }

    /** 解析配对的门；找不到（未加载 / 已被移除）返回 null。 */
    public PortalEntity partner() {
        if (this.partnerId == null) {
            return null;
        }
        if (this.partnerCache != null && this.partnerCache.isAlive()
                && this.partnerId.equals(this.partnerCache.getUUID())
                && this.partnerCache.level() == this.level()) {
            return this.partnerCache;
        }
        if (this.level() instanceof ServerLevel server) {
            for (final Entity entity : server.getAllEntities()) {
                if (entity instanceof PortalEntity portal && this.partnerId.equals(portal.getUUID())) {
                    this.partnerCache = portal;
                    return portal;
                }
            }
        }
        return null;
    }

    // ---- 主循环 ----

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel server)) {
            return;
        }
        this.age++;
        if (this.age % 2 == 0) {
            this.emitParticles(server);
        }
        this.tickContact(server);
    }

    private void tickContact(final ServerLevel server) {
        final List<Entity> touched = this.touching();
        final int need = PortalManager.contactTicks();
        final long now = server.getGameTime();

        for (final Entity entity : touched) {
            if (!PortalManager.canTravel(entity)) {
                continue;
            }
            final UUID id = entity.getUUID();
            int ticks = this.contact.getOrDefault(id, 0) + 1;
            if (ticks >= need && !PortalManager.cooling(entity, now)) {
                if (this.teleport(server, entity)) {
                    PortalManager.markTeleported(entity, now);
                    ticks = 0;
                }
            }
            this.contact.put(id, ticks);
        }

        // 已经离开的实体：接触计数清零
        if (!this.contact.isEmpty()) {
            final List<UUID> present = new ArrayList<>(touched.size());
            for (final Entity entity : touched) {
                present.add(entity.getUUID());
            }
            this.contact.keySet().retainAll(present);
        }
    }

    /**
     * 传送一个实体。
     *
     * @return 是否成功（没有目的地的单向出口会返回 false）
     */
    public boolean teleport(final ServerLevel server, final Entity entity) {
        final Destination destination = this.destination();
        if (destination == null) {
            return false;
        }
        entity.teleportTo(destination.pos().x, destination.pos().y, destination.pos().z);
        entity.fallDistance = 0.0F;
        entity.setDeltaMovement(destination.push());
        return true;
    }

    /** 从本体出发能到哪里。 */
    public Destination destination() {
        final PortalEntity partner = this.partner();
        if (this.role == ROLE_START) {
            if (partner == null) {
                return null;
            }
            return exitFrom(partner);
        }
        if (this.role == ROLE_END) {
            if (this.bidirectional && partner != null) {
                return exitFrom(partner);
            }
            if (this.exitPos != null) {
                return new Destination(this.exitPos, this.normal.scale(0.2D));
            }
            return null;
        }
        // ROLE_SINGLE
        return this.exitPos == null ? null : new Destination(this.exitPos, this.normal.scale(-0.2D));
    }

    /**
     * 从一扇门「出来」的落点。
     *
     * <p>沿门的法向让出门面，让落点落在接触判定之外（法向 1.0 容差之外），
     * 否则刚出来的实体仍贴着出口门，双向门会把它立刻吸回去，来回「乒乓」。</p>
     */
    private static Destination exitFrom(final PortalEntity partner) {
        final double offset = partner.radius + 0.9D;
        return new Destination(partner.position().add(partner.normal.scale(offset)), partner.normal.scale(0.35D));
    }

    /**
     * 传送目的地。
     *
     * @param pos  落点
     * @param push 落点给的初速度
     */
    public record Destination(Vec3 pos, Vec3 push) {
    }

    // ---- 接触 ----

    /** 当前与门面接触的实体。 */
    public List<Entity> touching() {
        final List<Entity> result = new ArrayList<>();
        if (this.level() == null) {
            return result;
        }
        for (final Entity entity : this.level().getEntities(this, this.contactBox())) {
            if (this.touches(entity)) {
                result.add(entity);
            }
        }
        return result;
    }

    private AABB contactBox() {
        final double inflate = this.radius + 0.8D;
        return new AABB(
                this.getX() - inflate, this.getY() - inflate, this.getZ() - inflate,
                this.getX() + inflate, this.getY() + inflate, this.getZ() + inflate
        );
    }

    /** 实体是否贴着门面（法向距离 ≤ 1.0 且平面内距离 ≤ 半径 + 0.4）。 */
    public boolean touches(final Entity entity) {
        final Vec3 rel = entity.getBoundingBox().getCenter().subtract(this.position());
        final double along = rel.dot(this.normal);
        if (Math.abs(along) > NORMAL_TOLERANCE) {
            return false;
        }
        final Vec3 planar = rel.subtract(this.normal.scale(along));
        final double limit = this.radius + 0.4D;
        return planar.lengthSqr() <= limit * limit;
    }

    // ---- 表现 ----

    private void emitParticles(final ServerLevel server) {
        final Vec3[] basis = PortalManager.basis(this.normal);
        final double time = server.getGameTime() * 0.12D;
        final int count = 10;
        for (int index = 0; index < count; index++) {
            final double angle = time + Math.PI * 2.0D * index / count;
            final double r = this.radius * (0.55D + 0.45D * ((index % 2) == 0 ? 1.0D : 0.4D));
            final Vec3 point = this.position()
                    .add(basis[0].scale(Math.cos(angle) * r))
                    .add(basis[1].scale(Math.sin(angle) * r));
            server.sendParticles(DUST, point.x, point.y, point.z, 1, 0.0D, 0.0D, 0.0D, 0.0D);
        }
        server.sendParticles(ParticleTypes.END_ROD, this.getX(), this.getY(), this.getZ(),
                1, 0.08D, 0.08D, 0.08D, 0.0D);
    }
}
