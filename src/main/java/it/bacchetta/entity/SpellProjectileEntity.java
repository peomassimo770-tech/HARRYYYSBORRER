package it.bacchetta.entity;

import it.bacchetta.spell.Spell;
import it.bacchetta.spell.SpellEffects;
import it.bacchetta.spell.SpellFx;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class SpellProjectileEntity extends ProjectileEntity {
    private static final TrackedData<Integer> SPELL_ID =
            DataTracker.registerData(SpellProjectileEntity.class, TrackedDataHandlerRegistry.INTEGER);

    private int life;

    public SpellProjectileEntity(EntityType<? extends SpellProjectileEntity> type, World world) {
        super(type, world);
        this.setNoGravity(true);
    }

    public void setSpell(Spell spell) {
        this.dataTracker.set(SPELL_ID, spell.ordinal());
    }

    public Spell getSpell() {
        return Spell.byIndex(this.dataTracker.get(SPELL_ID));
    }

    @Override
    protected void initDataTracker() {
        this.dataTracker.startTracking(SPELL_ID, 0);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.getWorld().isClient) return;
        ServerWorld sw = (ServerWorld) this.getWorld();
        Spell spell = getSpell();

        Vec3d start = this.getPos();
        Vec3d vel = this.getVelocity();
        HitResult hit = ProjectileUtil.getCollision(this, this::canHit);
        boolean hitSomething = hit.getType() != HitResult.Type.MISS;
        Vec3d end = hitSomething ? hit.getPos() : start.add(vel);

        SpellFx.trail(sw, spell, start, end, life);

        if (hitSomething) {
            this.setPosition(end);
            this.onCollision(hit);
            if (!this.isRemoved()) this.discard();
            return;
        }
        this.setPosition(end);
        if (++life > 70) {
            SpellFx.burst(sw, spell, end, 0.6, 12);
            this.discard();
        }
    }

    private LivingEntity ownerLiving() {
        return this.getOwner() instanceof LivingEntity l ? l : null;
    }

    @Override
    protected void onEntityHit(EntityHitResult result) {
        if (this.getWorld().isClient) return;
        SpellEffects.impact(getSpell(), (ServerWorld) this.getWorld(), ownerLiving(), result.getPos(),
                result.getEntity(), result.getEntity().getBlockPos(), null);
        this.discard();
    }

    @Override
    protected void onBlockHit(BlockHitResult result) {
        if (this.getWorld().isClient) return;
        SpellEffects.impact(getSpell(), (ServerWorld) this.getWorld(), ownerLiving(), result.getPos(),
                null, result.getBlockPos(), result.getSide());
        this.discard();
    }

    @Override
    protected void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        nbt.putInt("Spell", getSpell().ordinal());
    }

    @Override
    protected void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        if (nbt.contains("Spell")) this.dataTracker.set(SPELL_ID, nbt.getInt("Spell"));
    }
}
