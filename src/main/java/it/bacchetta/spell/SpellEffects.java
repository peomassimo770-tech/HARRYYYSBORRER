package it.bacchetta.spell;

import net.minecraft.block.AbstractFireBlock;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.block.FenceGateBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.ExperienceOrbEntity;
import net.minecraft.entity.ItemEntity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.GameRules;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class SpellEffects {
    private SpellEffects() {}

    // ------------------------------------------------------------------ utilità

    private static boolean canGrief(ServerWorld w) {
        return w.getGameRules().getBoolean(GameRules.DO_MOB_GRIEFING);
    }

    private static void eff(LivingEntity t, StatusEffect e, int ticks, int amp) {
        t.addStatusEffect(new StatusEffectInstance(e, ticks, amp));
    }

    private static DamageSource magic(ServerWorld w, @Nullable LivingEntity owner) {
        return owner != null ? w.getDamageSources().indirectMagic(owner, owner) : w.getDamageSources().magic();
    }

    private static void hurt(ServerWorld w, @Nullable LivingEntity owner, LivingEntity t, float amount) {
        t.damage(magic(w, owner), amount);
    }

    private static void push(Entity e, Vec3d v) {
        e.setVelocity(v);
        e.velocityModified = true;
        if (e instanceof ServerPlayerEntity sp) {
            sp.networkHandler.sendPacket(new EntityVelocityUpdateS2CPacket(sp));
        }
    }

    private static Vec3d away(@Nullable LivingEntity owner, Entity t) {
        if (owner == null) return new Vec3d(0, 0, 0);
        Vec3d d = t.getPos().subtract(owner.getPos());
        Vec3d flat = new Vec3d(d.x, 0, d.z);
        return flat.lengthSquared() < 1.0E-6 ? new Vec3d(0, 0, 0) : flat.normalize();
    }

    private static void sound(ServerWorld w, Vec3d p, SoundEvent s, float vol, float pitch) {
        w.playSound(null, p.x, p.y, p.z, s, SoundCategory.PLAYERS, vol, pitch);
    }

    private static List<LivingEntity> near(ServerWorld w, Vec3d c, double r, @Nullable Entity except) {
        return w.getEntitiesByClass(LivingEntity.class, Box.of(c, r * 2, r * 2, r * 2),
                e -> e.isAlive() && e != except && e.getPos().squaredDistanceTo(c) <= r * r);
    }

    // ------------------------------------------------------------------ incantesimi a proiettile

    public static void impact(Spell s, ServerWorld w, @Nullable LivingEntity owner, Vec3d pos,
                              @Nullable Entity hit, @Nullable BlockPos block, @Nullable Direction side) {
        LivingEntity t = hit instanceof LivingEntity l ? l : null;
        SpellFx.burst(w, s, pos, s == Spell.NOX_NOLEM ? 2.0 : 1.4, s == Spell.NOX_NOLEM ? 70 : 40);
        sound(w, pos, impactSound(s), 1.0f, 1.0f);

        switch (s) {
            case EXPELLIARMUS -> {
                if (t != null) {
                    if (t instanceof PlayerEntity pe) {
                        pe.dropSelectedItem(false);
                    } else {
                        ItemStack held = t.getMainHandStack();
                        if (!held.isEmpty()) {
                            t.equipStack(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                            ItemEntity ie = new ItemEntity(w, t.getX(), t.getEyeY(), t.getZ(), held);
                            ie.setVelocity(away(owner, t).multiply(0.3).add(0, 0.3, 0));
                            w.spawnEntity(ie);
                        }
                    }
                    push(t, away(owner, t).multiply(1.3).add(0, 0.35, 0));
                }
            }
            case STUPEFY -> {
                if (t != null) {
                    eff(t, StatusEffects.SLOWNESS, 120, 3);
                    eff(t, StatusEffects.NAUSEA, 120, 0);
                    eff(t, StatusEffects.BLINDNESS, 60, 0);
                    hurt(w, owner, t, 3f);
                    push(t, away(owner, t).multiply(0.6).add(0, 0.2, 0));
                }
            }
            case WINGARDIUM_LEVIOSA -> {
                if (t != null) {
                    eff(t, StatusEffects.LEVITATION, 100, 1);
                    push(t, new Vec3d(0, 0.4, 0));
                }
            }
            case LEVICORPUS -> {
                if (t != null) {
                    push(t, new Vec3d(0, 1.3, 0));
                    eff(t, StatusEffects.LEVITATION, 50, 3);
                    eff(t, StatusEffects.GLOWING, 120, 0);
                }
            }
            case PETRIFICUS_TOTALUS -> {
                if (t != null) {
                    eff(t, StatusEffects.SLOWNESS, 160, 6);
                    eff(t, StatusEffects.JUMP_BOOST, 160, 128);
                    eff(t, StatusEffects.WEAKNESS, 160, 3);
                    t.setVelocity(Vec3d.ZERO);
                    SpellFx.p(w, ParticleTypes.CLOUD, t.getPos().add(0, 1, 0), 20, 0.4, 0.02);
                }
            }
            case IMPEDIMENTA -> {
                if (t != null) {
                    eff(t, StatusEffects.SLOWNESS, 200, 3);
                    eff(t, StatusEffects.MINING_FATIGUE, 200, 1);
                }
            }
            case INCARCEROUS -> {
                if (t != null) {
                    eff(t, StatusEffects.SLOWNESS, 140, 6);
                    eff(t, StatusEffects.JUMP_BOOST, 140, 128);
                    for (int i = 0; i < 6; i++) {
                        SpellFx.p(w, SpellFx.dust(0xC9A66B, 1.2f), t.getPos().add(0, 0.3 * i, 0), 8, 0.35, 0.0);
                    }
                    if (canGrief(w)) {
                        for (int dy = 0; dy <= 1; dy++) {
                            BlockPos bp = t.getBlockPos().up(dy);
                            if (w.getBlockState(bp).isAir()) {
                                w.setBlockState(bp, Blocks.COBWEB.getDefaultState());
                                Zones.later(w, 140, () -> {
                                    if (w.getBlockState(bp).isOf(Blocks.COBWEB)) w.removeBlock(bp, false);
                                });
                            }
                        }
                    }
                }
            }
            case FLIPENDO -> {
                if (t != null) {
                    push(t, away(owner, t).multiply(1.6).add(0, 0.9, 0));
                    hurt(w, owner, t, 2f);
                }
            }
            case DEPULSO -> {
                if (t != null) {
                    push(t, away(owner, t).multiply(3.0).add(0, 0.3, 0));
                }
            }
            case RICTUSEMPRA -> {
                if (t != null) {
                    eff(t, StatusEffects.NAUSEA, 140, 0);
                    eff(t, StatusEffects.SLOWNESS, 100, 1);
                    hurt(w, owner, t, 1f);
                    sound(w, pos, SoundEvents.ENTITY_VILLAGER_CELEBRATE, 1f, 1.4f);
                }
            }
            case SILENCIO -> {
                if (t != null) {
                    t.setSilent(true);
                    eff(t, StatusEffects.WEAKNESS, 200, 1);
                    SpellFx.p(w, ParticleTypes.SOUL, t.getPos().add(0, 1.4, 0), 12, 0.3, 0.02);
                }
            }
            case OBLIVIATE -> {
                if (t != null) {
                    if (t instanceof MobEntity m) m.setTarget(null);
                    t.setAttacker(null);
                    eff(t, StatusEffects.NAUSEA, 120, 0);
                    SpellFx.p(w, ParticleTypes.ENCHANT, t.getPos().add(0, 1.6, 0), 40, 0.4, 0.5);
                }
            }
            case INCENDIO -> {
                if (t != null) {
                    t.setOnFireFor(8);
                } else if (block != null && side != null && canGrief(w)) {
                    BlockPos bp = block.offset(side);
                    if (w.getBlockState(bp).isAir() && AbstractFireBlock.getState(w, bp).canPlaceAt(w, bp)) {
                        w.setBlockState(bp, AbstractFireBlock.getState(w, bp));
                    }
                }
            }
            case AGUAMENTI -> {
                if (t != null) t.extinguish();
                BlockPos c = BlockPos.ofFloored(pos);
                for (BlockPos bp : BlockPos.iterate(c.add(-3, -3, -3), c.add(3, 3, 3))) {
                    BlockState st = w.getBlockState(bp);
                    if (st.isOf(Blocks.FIRE) || st.isOf(Blocks.SOUL_FIRE)) w.removeBlock(bp, false);
                }
                for (LivingEntity e : near(w, pos, 3.5, null)) e.extinguish();
                if (block != null && side != null) {
                    BlockPos bp = block.offset(side);
                    if (w.getBlockState(bp).isAir() && w.getFluidState(bp).isEmpty()) {
                        w.setBlockState(bp, Blocks.WATER.getDefaultState());
                    }
                }
            }
            case GLACIUS -> {
                if (t != null) {
                    t.setFrozenTicks(320);
                    eff(t, StatusEffects.SLOWNESS, 140, 3);
                }
                if (canGrief(w)) {
                    BlockPos c = BlockPos.ofFloored(pos);
                    for (BlockPos bp : BlockPos.iterate(c.add(-2, -2, -2), c.add(2, 2, 2))) {
                        BlockState st = w.getBlockState(bp);
                        if (st.isOf(Blocks.WATER) && st.getFluidState().isStill()) w.setBlockState(bp.toImmutable(), Blocks.ICE.getDefaultState());
                        else if (st.isOf(Blocks.LAVA) && st.getFluidState().isStill()) w.setBlockState(bp.toImmutable(), Blocks.OBSIDIAN.getDefaultState());
                    }
                }
            }
            case CONFRINGO -> w.createExplosion(owner, pos.x, pos.y, pos.z, 2.8f, true, World.ExplosionSourceType.MOB);
            case BOMBARDA -> w.createExplosion(owner, pos.x, pos.y, pos.z, 3.5f, false, World.ExplosionSourceType.MOB);
            case BOMBARDA_MAXIMA -> w.createExplosion(owner, pos.x, pos.y, pos.z, 7.0f, false, World.ExplosionSourceType.MOB);
            case REDUCTO -> {
                if (canGrief(w)) {
                    BlockPos c = BlockPos.ofFloored(pos);
                    for (BlockPos bp : BlockPos.iterate(c.add(-2, -2, -2), c.add(2, 2, 2))) {
                        if (bp.getSquaredDistance(c) > 6) continue;
                        BlockState st = w.getBlockState(bp);
                        float hard = st.getHardness(w, bp);
                        if (!st.isAir() && hard >= 0 && hard < 50) {
                            w.breakBlock(bp.toImmutable(), true, owner);
                        }
                    }
                }
                if (t != null) hurt(w, owner, t, 4f);
            }
            case DIFFINDO -> {
                if (t != null) {
                    hurt(w, owner, t, 8f);
                    Vec3d c = t.getPos().add(0, t.getHeight() / 2, 0);
                    for (int i = 0; i < 12; i++) {
                        SpellFx.p(w, SpellFx.dust(0xFFFFFF, 1.0f), c.add(-0.6 + i * 0.1, 0.6 - i * 0.1, 0), 1, 0.0, 0.0);
                    }
                }
            }
            case ALOHOMORA -> toggleOpenable(w, owner, block, true);
            case COLLOPORTUS -> toggleOpenable(w, owner, block, false);
            case SECTUMSEMPRA -> {
                if (t != null) {
                    hurt(w, owner, t, 10f);
                    eff(t, StatusEffects.WITHER, 80, 1);
                    eff(t, StatusEffects.WEAKNESS, 120, 1);
                    Vec3d c = t.getPos().add(0, t.getHeight() / 2, 0);
                    for (int k = 0; k < 3; k++) {
                        for (int i = 0; i < 14; i++) {
                            SpellFx.p(w, SpellFx.dust(0xCC0000, 1.3f), c.add(-0.7 + i * 0.1, 0.7 - i * 0.1 + k * 0.15, 0), 1, 0.03, 0.0);
                        }
                    }
                    for (int i = 1; i <= 5; i++) {
                        final LivingEntity victim = t;
                        Zones.later(w, i * 20, () -> {
                            if (victim.isAlive()) {
                                hurt(w, owner, victim, 1.5f);
                                SpellFx.p(w, SpellFx.dust(0xAA0000, 1.2f), victim.getPos().add(0, 1, 0), 8, 0.3, 0.0);
                            }
                        });
                    }
                }
            }
            case CRUCIO -> {
                if (t != null) {
                    hurt(w, owner, t, 4f);
                    eff(t, StatusEffects.NAUSEA, 220, 0);
                    eff(t, StatusEffects.SLOWNESS, 160, 1);
                    eff(t, StatusEffects.MINING_FATIGUE, 200, 1);
                    eff(t, StatusEffects.WEAKNESS, 200, 1);
                    for (int i = 1; i <= 6; i++) {
                        final LivingEntity victim = t;
                        Zones.later(w, i * 12, () -> {
                            if (victim.isAlive()) {
                                hurt(w, owner, victim, 1f);
                                sound(w, victim.getPos(), SoundEvents.ENTITY_PLAYER_HURT, 1f, 0.6f);
                                SpellFx.p(w, SpellFx.dust(0xFF2020, 1.2f), victim.getPos().add(0, 1, 0), 10, 0.4, 0.0);
                            }
                        });
                    }
                }
            }
            case AVADA_KEDAVRA -> {
                if (t != null) {
                    t.damage(magic(w, owner), 1000f);
                    SpellFx.p(w, ParticleTypes.ELECTRIC_SPARK, t.getPos().add(0, 1, 0), 60, 0.5, 0.8);
                }
            }
            case TABULA_MORTEM -> tabula(w, owner, pos);
            case JUSIS_JUREM -> {
                if (t != null) jusis(w, owner, t);
            }
            case NOX_NOLEM -> {
                for (LivingEntity e : near(w, pos, 3.5, owner)) {
                    boolean direct = e == t;
                    hurt(w, owner, e, direct ? 10f : 5f);
                    eff(e, StatusEffects.BLINDNESS, 120, 0);
                    eff(e, StatusEffects.DARKNESS, 160, 0);
                    eff(e, StatusEffects.WITHER, 60, 0);
                    Vec3d dir = e.getPos().subtract(pos);
                    push(e, new Vec3d(dir.x, 0, dir.z).normalize().multiply(direct ? 1.2 : 0.7).add(0, 0.3, 0));
                }
                // nube nera che resta
                Zones.add(w, (ww, age) -> {
                    if (age > 50) return false;
                    SpellFx.p(ww, SpellFx.dust(0x000000, 3.0f), pos, 6, 1.3, 0.0);
                    SpellFx.p(ww, ParticleTypes.LARGE_SMOKE, pos, 4, 1.0, 0.02);
                    SpellFx.p(ww, ParticleTypes.SQUID_INK, pos, 2, 1.0, 0.03);
                    return true;
                });
            }
            case DRAGONIX -> dragonix(w, owner, pos);
            case ARDEMONIO -> ardemonio(w, owner, pos);
            case FINITE_INCANTATEM -> {
                if (t != null) {
                    t.clearStatusEffects();
                    t.setSilent(false);
                    t.extinguish();
                    t.setFrozenTicks(0);
                }
                SpellFx.p(w, ParticleTypes.END_ROD, pos, 40, 0.8, 0.1);
            }
            case EXPECTO_PATRONUM -> patronum(w, owner, pos);
            default -> { }
        }
    }

    private static SoundEvent impactSound(Spell s) {
        return switch (s.style) {
            case BLACK -> SoundEvents.ENTITY_WITHER_SHOOT;
            case FIRE -> SoundEvents.ENTITY_BLAZE_SHOOT;
            case DRAGON -> SoundEvents.ENTITY_ENDER_DRAGON_SHOOT;
            case ICE -> SoundEvents.BLOCK_GLASS_BREAK;
            case BLOOD -> SoundEvents.ENTITY_PLAYER_ATTACK_SWEEP;
            case GREEN -> SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER;
            case WATER -> SoundEvents.ENTITY_GENERIC_SPLASH;
            case SOUL -> SoundEvents.PARTICLE_SOUL_ESCAPE;
            default -> SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE;
        };
    }

    private static void toggleOpenable(ServerWorld w, @Nullable LivingEntity owner, @Nullable BlockPos bp, boolean open) {
        if (bp == null) return;
        BlockState st = w.getBlockState(bp);
        if (st.getBlock() instanceof DoorBlock door) {
            door.setOpen(owner, w, st, bp, open);
        } else if (st.getBlock() instanceof TrapdoorBlock || st.getBlock() instanceof FenceGateBlock) {
            w.setBlockState(bp, st.with(Properties.OPEN, open), 10);
            sound(w, Vec3d.ofCenter(bp), open ? SoundEvents.BLOCK_WOODEN_DOOR_OPEN : SoundEvents.BLOCK_WOODEN_DOOR_CLOSE, 1f, 1f);
        }
    }

    // ------------------------------------------------------------------ incantesimi speciali

    /** Tabula Mortem: una "tavola della morte" nera sul terreno; chi ci sta sopra marcisce. */
    private static void tabula(ServerWorld w, @Nullable LivingEntity owner, Vec3d c) {
        final double half = 3.0;
        final double y = c.y + 0.08;
        Zones.add(w, (ww, age) -> {
            if (age > 220) return false;
            double h = half * Math.min(1.0, age / 12.0);
            // bordo della tavola
            for (int i = 0; i <= 24; i++) {
                double f = -h + 2 * h * i / 24.0;
                SpellFx.p(ww, SpellFx.dust(0x000000, 1.6f), new Vec3d(c.x + f, y, c.z - h), 1, 0, 0);
                SpellFx.p(ww, SpellFx.dust(0x000000, 1.6f), new Vec3d(c.x + f, y, c.z + h), 1, 0, 0);
                SpellFx.p(ww, SpellFx.dust(0x000000, 1.6f), new Vec3d(c.x - h, y, c.z + f), 1, 0, 0);
                SpellFx.p(ww, SpellFx.dust(0x000000, 1.6f), new Vec3d(c.x + h, y, c.z + f), 1, 0, 0);
            }
            // fiamme d'anima agli angoli
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    SpellFx.p(ww, ParticleTypes.SOUL_FIRE_FLAME, new Vec3d(c.x + sx * h, y + 0.2, c.z + sz * h), 2, 0.05, 0.01);
                }
            }
            // incisione: due ossa incrociate
            for (int i = -10; i <= 10; i++) {
                double f = i * 0.2 * (h / half);
                SpellFx.p(ww, SpellFx.dust(0xDDDDCC, 1.0f), new Vec3d(c.x + f, y, c.z + f), 1, 0, 0);
                SpellFx.p(ww, SpellFx.dust(0xDDDDCC, 1.0f), new Vec3d(c.x + f, y, c.z - f), 1, 0, 0);
            }
            // anime che salgono
            SpellFx.p(ww, ParticleTypes.SOUL, new Vec3d(c.x, y + 0.2, c.z), 3, h * 0.7, 0.03);
            SpellFx.p(ww, SpellFx.dust(0x111111, 2.0f), new Vec3d(c.x, y + 0.2, c.z), 5, h * 0.7, 0.0);
            if (age % 10 == 0 && age > 10) {
                Box box = new Box(c.x - half, c.y - 1, c.z - half, c.x + half, c.y + 3, c.z + half);
                for (LivingEntity e : ww.getEntitiesByClass(LivingEntity.class, box, x -> x.isAlive() && x != owner)) {
                    hurt(ww, owner, e, 2f);
                    eff(e, StatusEffects.WITHER, 60, 1);
                    eff(e, StatusEffects.WEAKNESS, 80, 1);
                    eff(e, StatusEffects.SLOWNESS, 40, 1);
                    SpellFx.p(ww, ParticleTypes.SOUL, e.getPos().add(0, 1, 0), 6, 0.3, 0.05);
                }
            }
            return true;
        });
    }

    /** Jusis Jurem: giuramento vincolante. Il bersaglio giura di non attaccare chi lancia l'incantesimo. */
    private static void jusis(ServerWorld w, @Nullable LivingEntity owner, LivingEntity t) {
        eff(t, StatusEffects.SLOWNESS, 100, 5);
        eff(t, StatusEffects.WEAKNESS, 600, 4);
        eff(t, StatusEffects.GLOWING, 600, 0);
        if (t instanceof MobEntity m) m.setTarget(null);
        Zones.add(w, (ww, age) -> {
            if (age > 600 || !t.isAlive()) return false;
            if (age % 4 == 0) {
                // catene dorate attorno al bersaglio
                for (int i = 0; i < 16; i++) {
                    double a = age * 0.25 + i * (Math.PI * 2 / 16.0);
                    double yy = 0.2 + (i % 4) * 0.45;
                    SpellFx.p(ww, SpellFx.dust(0xFFD700, 1.0f), t.getPos().add(Math.cos(a) * 0.7, yy, Math.sin(a) * 0.7), 1, 0, 0);
                }
            }
            if (age % 5 == 0 && t instanceof MobEntity m && m.getTarget() == owner) {
                m.setTarget(null);
                m.setAttacker(null);
            }
            return true;
        });
    }

    private static void dragonix(ServerWorld w, @Nullable LivingEntity owner, Vec3d c) {
        w.createExplosion(owner, c.x, c.y, c.z, 2.5f, false, World.ExplosionSourceType.NONE);
        sound(w, c, SoundEvents.ENTITY_ENDER_DRAGON_GROWL, 1.2f, 1.2f);
        Zones.add(w, (ww, age) -> {
            if (age > 110) return false;
            SpellFx.p(ww, ParticleTypes.DRAGON_BREATH, c.add(0, 0.4, 0), 10, 1.8, 0.01);
            SpellFx.p(ww, ParticleTypes.FLAME, c.add(0, 0.4, 0), 4, 1.5, 0.02);
            SpellFx.ring(ww, SpellFx.dust(0xAA33FF, 1.4f), c, 3.5, 24, 0.2);
            if (age % 10 == 0) {
                for (LivingEntity e : near(ww, c, 4.0, owner)) {
                    e.setOnFireFor(4);
                    hurt(ww, owner, e, 3f);
                }
            }
            return true;
        });
    }

    private static void ardemonio(ServerWorld w, @Nullable LivingEntity owner, Vec3d c) {
        sound(w, c, SoundEvents.ITEM_FIRECHARGE_USE, 1.5f, 0.5f);
        Zones.add(w, (ww, age) -> {
            if (age > 170) return false;
            Random r = ww.getRandom();
            double radius = 2.0 + Math.min(age, 40) * 0.075;
            for (int i = 0; i < 6; i++) {
                double a = r.nextDouble() * Math.PI * 2;
                double d = r.nextDouble() * radius;
                Vec3d p = c.add(Math.cos(a) * d, 0.2 + r.nextDouble() * (1.5 + d * 0.5), Math.sin(a) * d);
                SpellFx.p(ww, ParticleTypes.FLAME, p, 2, 0.15, 0.04);
                SpellFx.p(ww, ParticleTypes.LAVA, p, 1, 0.1, 0.0);
            }
            SpellFx.p(ww, ParticleTypes.LARGE_SMOKE, c.add(0, 2.5, 0), 3, radius * 0.4, 0.04);
            if (age % 5 == 0) {
                for (LivingEntity e : near(ww, c, radius, owner)) {
                    e.setOnFireFor(10);
                    hurt(ww, owner, e, 3f);
                }
            }
            if (age % 8 == 0 && canGrief(ww)) {
                double a = r.nextDouble() * Math.PI * 2;
                double d = r.nextDouble() * radius;
                BlockPos bp = BlockPos.ofFloored(c.x + Math.cos(a) * d, c.y, c.z + Math.sin(a) * d);
                if (ww.getBlockState(bp).isAir() && AbstractFireBlock.getState(ww, bp).canPlaceAt(ww, bp)) {
                    ww.setBlockState(bp, AbstractFireBlock.getState(ww, bp));
                }
            }
            return true;
        });
    }

    private static void patronum(ServerWorld w, @Nullable LivingEntity owner, Vec3d c) {
        sound(w, c, SoundEvents.BLOCK_BEACON_ACTIVATE, 1.5f, 1.6f);
        for (LivingEntity e : near(w, c, 8.0, owner)) {
            if (e instanceof HostileEntity || e.isUndead()) {
                hurt(w, owner, e, 12f);
                eff(e, StatusEffects.GLOWING, 100, 0);
                eff(e, StatusEffects.SLOWNESS, 60, 1);
                Vec3d dir = e.getPos().subtract(c);
                push(e, new Vec3d(dir.x, 0, dir.z).normalize().multiply(1.6).add(0, 0.4, 0));
            }
        }
        if (owner != null) {
            eff(owner, StatusEffects.REGENERATION, 100, 1);
            eff(owner, StatusEffects.RESISTANCE, 100, 1);
        }
        Zones.add(w, (ww, age) -> {
            if (age > 30) return false;
            double rr = 0.4 + age * 0.28;
            SpellFx.ring(ww, SpellFx.dust(0xDDF6FF, 1.4f), c, rr, 36, 0.3 + age * 0.03);
            SpellFx.ring(ww, SpellFx.dust(0x8FD8FF, 1.2f), c, rr * 0.7, 24, 0.6 + age * 0.05);
            SpellFx.p(ww, ParticleTypes.END_ROD, c.add(0, 0.8, 0), 8, rr * 0.5, 0.05);
            return true;
        });
    }

    // ------------------------------------------------------------------ incantesimi su sé stessi

    public static boolean castSelf(Spell s, ServerWorld w, ServerPlayerEntity pl) {
        Vec3d pos = pl.getPos();
        switch (s) {
            case APPARIZIONE -> {
                return apparition(w, pl);
            }
            case LUMOS -> {
                eff(pl, StatusEffects.NIGHT_VISION, 6000, 0);
                SpellFx.burst(w, s, pl.getEyePos().add(pl.getRotationVec(1f).multiply(1.2)), 1.2, 30);
                sound(w, pos, SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1f, 1.5f);
            }
            case LUMOS_MAXIMA -> {
                eff(pl, StatusEffects.NIGHT_VISION, 6000, 0);
                Vec3d c = pl.getPos().add(0, 1, 0);
                for (LivingEntity e : near(w, c, 14, pl)) {
                    eff(e, StatusEffects.GLOWING, 300, 0);
                    if (e.isUndead()) {
                        e.setOnFireFor(8);
                        hurt(w, pl, e, 10f);
                    }
                }
                Zones.add(w, (ww, age) -> {
                    if (age > 25) return false;
                    double rr = 0.5 + age * 0.6;
                    SpellFx.ring(ww, SpellFx.dust(0xFFFFFF, 2.0f), c, rr, 48, 0);
                    SpellFx.p(ww, ParticleTypes.END_ROD, c, 12, rr * 0.5, 0.12);
                    return true;
                });
                sound(w, pos, SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.5f, 1.4f);
            }
            case NOX -> {
                pl.removeStatusEffect(StatusEffects.NIGHT_VISION);
                pl.removeStatusEffect(StatusEffects.GLOWING);
                SpellFx.burst(w, s, pl.getEyePos().add(pl.getRotationVec(1f).multiply(1.0)), 1.0, 20);
            }
            case PROTEGO -> {
                eff(pl, StatusEffects.RESISTANCE, 140, 2);
                eff(pl, StatusEffects.ABSORPTION, 140, 1);
                sound(w, pos, SoundEvents.ITEM_SHIELD_BLOCK, 1f, 1.2f);
                Zones.add(w, (ww, age) -> {
                    if (age > 140 || !pl.isAlive() || pl.isRemoved()) return false;
                    Vec3d c = pl.getPos().add(0, pl.getHeight() / 2, 0);
                    Random r = ww.getRandom();
                    for (int i = 0; i < 30; i++) {
                        Vec3d dv = new Vec3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize().multiply(2.4);
                        SpellFx.p(ww, SpellFx.dust(i % 2 == 0 ? 0x66CCFF : 0xFFFFFF, 1.0f), c.add(dv), 1, 0, 0);
                    }
                    for (Entity e : ww.getOtherEntities(pl, Box.of(c, 8, 8, 8))) {
                        double dist = e.getPos().distanceTo(c);
                        if (e instanceof ProjectileEntity && dist < 3.4) {
                            Vec3d toCenter = c.subtract(e.getPos());
                            if (e.getVelocity().dotProduct(toCenter) > 0) {
                                e.setVelocity(e.getVelocity().multiply(-1.0));
                                e.velocityModified = true;
                                SpellFx.p(ww, ParticleTypes.CRIT, e.getPos(), 10, 0.2, 0.2);
                            }
                        } else if (e instanceof LivingEntity && dist < 2.8) {
                            Vec3d dir = e.getPos().subtract(c);
                            push(e, new Vec3d(dir.x, 0, dir.z).normalize().multiply(0.6).add(0, 0.1, 0));
                        }
                    }
                    return true;
                });
            }
            case EPISKEY -> {
                pl.heal(10f);
                eff(pl, StatusEffects.REGENERATION, 100, 1);
                pl.extinguish();
                SpellFx.p(w, ParticleTypes.HEART, pos.add(0, 1.8, 0), 8, 0.4, 0.0);
                SpellFx.p(w, ParticleTypes.HAPPY_VILLAGER, pos.add(0, 1, 0), 25, 0.5, 0.0);
                sound(w, pos, SoundEvents.ENTITY_PLAYER_LEVELUP, 0.8f, 1.5f);
            }
            case ACCIO -> {
                Vec3d target = pl.getPos().add(0, 0.6, 0);
                Box box = Box.of(pl.getPos(), 32, 32, 32);
                for (ItemEntity ie : w.getEntitiesByClass(ItemEntity.class, box, e -> e.getPos().squaredDistanceTo(pl.getPos()) < 256)) {
                    pull(w, ie, target, s);
                }
                for (ExperienceOrbEntity xp : w.getEntitiesByClass(ExperienceOrbEntity.class, box, e -> e.getPos().squaredDistanceTo(pl.getPos()) < 256)) {
                    pull(w, xp, target, s);
                }
                SpellFx.burst(w, s, pl.getEyePos().add(pl.getRotationVec(1f)), 1.0, 25);
            }
            case ASCENDIO -> {
                push(pl, new Vec3d(pl.getVelocity().x, 1.6, pl.getVelocity().z));
                eff(pl, StatusEffects.SLOW_FALLING, 160, 0);
                Zones.add(w, (ww, age) -> {
                    if (age > 20) return false;
                    SpellFx.p(ww, ParticleTypes.CLOUD, pl.getPos(), 6, 0.3, 0.02);
                    SpellFx.p(ww, ParticleTypes.END_ROD, pl.getPos(), 4, 0.3, 0.03);
                    SpellFx.ring(ww, SpellFx.dust(0x99DDFF, 1.2f), pl.getPos(), 0.8 + age * 0.05, 16, 0);
                    return true;
                });
            }
            case REPARO -> {
                for (int i = 0; i < pl.getInventory().size(); i++) {
                    ItemStack st = pl.getInventory().getStack(i);
                    if (st.isDamageable() && st.isDamaged()) {
                        st.setDamage(Math.max(0, st.getDamage() - Math.max(1, st.getMaxDamage() / 4)));
                    }
                }
                SpellFx.p(w, ParticleTypes.HAPPY_VILLAGER, pos.add(0, 1, 0), 30, 0.6, 0.0);
                sound(w, pos, SoundEvents.BLOCK_ANVIL_USE, 0.6f, 1.5f);
            }
            default -> { }
        }
        return true;
    }

    private static void pull(ServerWorld w, Entity e, Vec3d target, Spell s) {
        Vec3d d = target.subtract(e.getPos());
        double len = Math.max(0.1, d.length());
        push(e, d.multiply(1.0 / len).multiply(Math.min(1.6, 0.4 + len * 0.1)));
        SpellFx.p(w, SpellFx.dust(s.c1, 1.0f), e.getPos(), 4, 0.15, 0.0);
    }

    /** Apparizione: ti trasformi in fumo nero e sfrecci in avanti lasciando una scia nera. */
    private static boolean apparition(ServerWorld w, ServerPlayerEntity pl) {
        Vec3d eye = pl.getEyePos();
        Vec3d look = pl.getRotationVec(1f).normalize();
        double max = 32.0;
        BlockHitResult hr = w.raycast(new RaycastContext(eye, eye.add(look.multiply(max)),
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, pl));
        double dist = hr.getType() == HitResult.Type.MISS ? max : eye.distanceTo(hr.getPos()) - 0.7;
        double eyeOffset = pl.getEyeY() - pl.getY();
        Vec3d dest = null;
        for (double dd = dist; dd >= 1.0; dd -= 0.5) {
            Vec3d feet = eye.add(look.multiply(dd)).subtract(0, eyeOffset, 0);
            Box moved = pl.getBoundingBox().offset(feet.subtract(pl.getPos()));
            if (w.isSpaceEmpty(pl, moved)) {
                dest = feet;
                break;
            }
        }
        if (dest == null) {
            pl.sendMessage(Text.literal("Non c'è spazio per Materializzarti!").formatted(Formatting.DARK_GRAY), true);
            return false;
        }
        final Vec3d start = pl.getPos().add(0, 1.0, 0);
        final Vec3d end = dest.add(0, 1.0, 0);

        sound(w, start, SoundEvents.ENTITY_PHANTOM_AMBIENT, 1.4f, 0.5f);
        smokeColumn(w, start);
        smokeLine(w, start, end, 1.0);

        pl.teleport(w, dest.x, dest.y, dest.z, pl.getYaw(), pl.getPitch());
        pl.fallDistance = 0;
        eff(pl, StatusEffects.RESISTANCE, 30, 4);
        eff(pl, StatusEffects.INVISIBILITY, 20, 0);

        smokeColumn(w, end);
        sound(w, end, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 1.2f, 0.5f);

        // la scia resta nell'aria e si dissolve lentamente
        Zones.add(w, (ww, age) -> {
            if (age > 40) return false;
            double density = 1.0 - age / 40.0;
            smokeLine(ww, start, end, 0.35 * density + 0.05);
            return true;
        });
        return true;
    }

    private static void smokeColumn(ServerWorld w, Vec3d c) {
        for (int layer = 0; layer < 12; layer++) {
            double y = -1.0 + layer * 0.25;
            double rr = 0.3 + 0.55 * Math.sin(layer * 0.35);
            SpellFx.ring(w, SpellFx.dust(0x000000, 2.4f), c.add(0, y, 0), rr, 14, 0);
            SpellFx.ring(w, SpellFx.dust(0x2A0A3A, 1.8f), c.add(0, y, 0), rr * 0.6, 8, 0);
        }
        SpellFx.p(w, ParticleTypes.LARGE_SMOKE, c, 40, 0.5, 0.08);
        SpellFx.p(w, ParticleTypes.SQUID_INK, c, 30, 0.5, 0.12);
        SpellFx.p(w, ParticleTypes.SOUL, c, 10, 0.4, 0.05);
    }

    private static void smokeLine(ServerWorld w, Vec3d a, Vec3d b, double density) {
        Vec3d d = b.subtract(a);
        double len = d.length();
        if (len < 0.01) return;
        Vec3d dir = d.multiply(1.0 / len);
        Vec3d ref = Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(ref).normalize();
        Vec3d v = dir.crossProduct(u).normalize();
        Random r = w.getRandom();
        int n = (int) Math.ceil(len / 0.35);
        for (int i = 0; i <= n; i++) {
            if (r.nextDouble() > density) continue;
            double f = (double) i / n;
            Vec3d p = a.add(d.multiply(f));
            double ang = f * 25.0;
            double rad = 0.45 + 0.15 * Math.sin(f * 12.0);
            Vec3d sp = p.add(u.multiply(Math.cos(ang) * rad)).add(v.multiply(Math.sin(ang) * rad));
            SpellFx.p(w, SpellFx.dust(0x000000, 2.8f), p, 3, 0.28, 0.0);
            SpellFx.p(w, SpellFx.dust(0x1A0526, 2.2f), sp, 2, 0.1, 0.0);
            SpellFx.p(w, ParticleTypes.LARGE_SMOKE, p, 2, 0.25, 0.015);
            if (i % 2 == 0) SpellFx.p(w, ParticleTypes.SQUID_INK, p, 1, 0.2, 0.03);
        }
    }
}
