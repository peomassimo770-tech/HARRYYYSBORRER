package it.bacchetta.spell;

import net.minecraft.particle.DustColorTransitionParticleEffect;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import org.joml.Vector3f;

/** Tutti gli effetti visivi: scie, esplosioni di particelle, spirali. */
public final class SpellFx {
    private SpellFx() {}

    public static Vector3f vec(int rgb) {
        return new Vector3f(((rgb >> 16) & 255) / 255f, ((rgb >> 8) & 255) / 255f, (rgb & 255) / 255f);
    }

    public static DustParticleEffect dust(int rgb, float size) {
        return new DustParticleEffect(vec(rgb), size);
    }

    public static DustColorTransitionParticleEffect trans(int a, int b, float size) {
        return new DustColorTransitionParticleEffect(vec(a), vec(b), size);
    }

    public static void p(ServerWorld w, ParticleEffect e, Vec3d pos, int count, double spread, double speed) {
        w.spawnParticles(e, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
    }

    /** Scia del proiettile: doppia elica + nucleo + particelle tipiche dello stile. */
    public static void trail(ServerWorld w, Spell s, Vec3d from, Vec3d to, int t) {
        Vec3d d = to.subtract(from);
        double len = d.length();
        if (len < 1.0E-4) return;
        Vec3d dir = d.multiply(1.0 / len);
        Vec3d ref = Math.abs(dir.y) > 0.95 ? new Vec3d(1, 0, 0) : new Vec3d(0, 1, 0);
        Vec3d u = dir.crossProduct(ref).normalize();
        Vec3d v = dir.crossProduct(u).normalize();
        boolean black = s.style == Spell.Style.BLACK;
        int steps = Math.max(1, (int) Math.ceil(len / 0.3));
        double radius = black ? 0.36 : 0.26;
        for (int i = 0; i <= steps; i++) {
            double f = (double) i / steps;
            Vec3d p = from.add(d.multiply(f));
            double a = (t + f) * 0.85;
            Vec3d h1 = p.add(u.multiply(Math.cos(a) * radius)).add(v.multiply(Math.sin(a) * radius));
            Vec3d h2 = p.add(u.multiply(Math.cos(a + Math.PI) * radius)).add(v.multiply(Math.sin(a + Math.PI) * radius));
            p(w, dust(s.c1, black ? 1.6f : 1.0f), h1, 1, 0.0, 0.0);
            p(w, dust(s.c2, black ? 1.4f : 1.0f), h2, 1, 0.0, 0.0);
            p(w, trans(s.c1, s.c2, black ? 2.4f : 1.4f), p, 1, 0.03, 0.0);
            extras(w, s, p, i);
        }
    }

    private static void extras(ServerWorld w, Spell s, Vec3d p, int i) {
        switch (s.style) {
            case BLACK -> {
                p(w, dust(0x000000, 2.6f), p, 3, 0.16, 0.0);
                p(w, dust(0x1A0526, 2.0f), p, 2, 0.22, 0.0);
                p(w, ParticleTypes.LARGE_SMOKE, p, 2, 0.14, 0.012);
                if (i % 2 == 0) p(w, ParticleTypes.SQUID_INK, p, 1, 0.12, 0.02);
                if (i % 3 == 0) p(w, ParticleTypes.SOUL, p, 1, 0.1, 0.01);
            }
            case FIRE -> {
                p(w, ParticleTypes.FLAME, p, 2, 0.1, 0.012);
                if (i % 2 == 0) p(w, ParticleTypes.SMOKE, p, 1, 0.1, 0.01);
                if (i % 4 == 0) p(w, ParticleTypes.LAVA, p, 1, 0.1, 0.0);
            }
            case DRAGON -> {
                p(w, ParticleTypes.DRAGON_BREATH, p, 3, 0.14, 0.01);
                p(w, ParticleTypes.FLAME, p, 1, 0.1, 0.01);
                if (i % 3 == 0) p(w, ParticleTypes.SMOKE, p, 1, 0.1, 0.01);
            }
            case ICE -> {
                p(w, ParticleTypes.SNOWFLAKE, p, 2, 0.12, 0.01);
                if (i % 2 == 0) p(w, ParticleTypes.END_ROD, p, 1, 0.06, 0.005);
            }
            case BLOOD -> {
                p(w, dust(0xAA0000, 1.3f), p, 2, 0.1, 0.0);
                if (i % 3 == 0) p(w, ParticleTypes.CRIT, p, 1, 0.1, 0.05);
            }
            case LIGHT -> {
                p(w, ParticleTypes.END_ROD, p, 1, 0.05, 0.006);
                if (i % 2 == 0) p(w, ParticleTypes.ENCHANT, p, 2, 0.2, 0.2);
            }
            case GREEN -> {
                p(w, ParticleTypes.ELECTRIC_SPARK, p, 2, 0.14, 0.2);
                p(w, dust(0x00FF33, 1.4f), p, 2, 0.12, 0.0);
            }
            case WATER -> {
                p(w, ParticleTypes.SPLASH, p, 3, 0.12, 0.1);
                if (i % 2 == 0) p(w, ParticleTypes.BUBBLE, p, 1, 0.1, 0.0);
            }
            case SOUL -> {
                p(w, ParticleTypes.SOUL, p, 1, 0.1, 0.01);
                p(w, ParticleTypes.SOUL_FIRE_FLAME, p, 1, 0.08, 0.005);
            }
            default -> {
                p(w, ParticleTypes.ENCHANTED_HIT, p, 1, 0.1, 0.05);
                if (i % 2 == 0) p(w, ParticleTypes.CRIT, p, 1, 0.08, 0.02);
            }
        }
    }

    /** Esplosione di particelle sferica nel colore dell'incantesimo. */
    public static void burst(ServerWorld w, Spell s, Vec3d c, double radius, int n) {
        Random r = w.getRandom();
        boolean black = s.style == Spell.Style.BLACK;
        for (int i = 0; i < n; i++) {
            Vec3d dv = new Vec3d(r.nextGaussian(), r.nextGaussian(), r.nextGaussian()).normalize()
                    .multiply(radius * (0.35 + 0.65 * r.nextDouble()));
            p(w, dust(i % 2 == 0 ? s.c1 : s.c2, black ? 2.2f : 1.4f), c.add(dv), 1, 0.0, 0.0);
        }
        p(w, ParticleTypes.FLASH, c, 1, 0.0, 0.0);
        switch (s.style) {
            case BLACK -> {
                p(w, ParticleTypes.LARGE_SMOKE, c, 25, radius * 0.5, 0.06);
                p(w, ParticleTypes.SQUID_INK, c, 20, radius * 0.5, 0.1);
                p(w, ParticleTypes.SOUL, c, 10, radius * 0.4, 0.05);
            }
            case FIRE -> {
                p(w, ParticleTypes.FLAME, c, 30, radius * 0.5, 0.1);
                p(w, ParticleTypes.LAVA, c, 8, radius * 0.5, 0.0);
            }
            case DRAGON -> {
                p(w, ParticleTypes.DRAGON_BREATH, c, 40, radius * 0.6, 0.06);
                p(w, ParticleTypes.FLAME, c, 20, radius * 0.5, 0.08);
            }
            case ICE -> p(w, ParticleTypes.SNOWFLAKE, c, 40, radius * 0.6, 0.1);
            case BLOOD -> p(w, ParticleTypes.CRIT, c, 25, radius * 0.5, 0.3);
            case LIGHT -> p(w, ParticleTypes.END_ROD, c, 30, radius * 0.5, 0.15);
            case GREEN -> p(w, ParticleTypes.ELECTRIC_SPARK, c, 40, radius * 0.5, 0.5);
            case WATER -> p(w, ParticleTypes.SPLASH, c, 50, radius * 0.5, 0.2);
            case SOUL -> p(w, ParticleTypes.SOUL, c, 25, radius * 0.5, 0.1);
            default -> p(w, ParticleTypes.ENCHANTED_HIT, c, 30, radius * 0.5, 0.3);
        }
    }

    /** Anello orizzontale di particelle. */
    public static void ring(ServerWorld w, ParticleEffect e, Vec3d c, double radius, int points, double yOffset) {
        for (int i = 0; i < points; i++) {
            double a = 2 * Math.PI * i / points;
            p(w, e, c.add(Math.cos(a) * radius, yOffset, Math.sin(a) * radius), 1, 0.0, 0.0);
        }
    }
}
