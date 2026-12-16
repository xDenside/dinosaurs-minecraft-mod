package com.xdenside.dinosaurs.client.life;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** The weather moods' particles: low morning fog, the shimmer over hot rock, and a dust devil's dust. All fade in and out. */
final class MoodParticle extends SingleQuadParticle {
    private final float strength;
    private final float fromSize;
    private final float toSize;
    private final float wobble;
    private final float drag;
    private final float phase;

    private MoodParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, RandomSource random,
                         int life, float strength, float fromSize, float toSize, float wobble, float drag) {
        super(level, x, y, z, sprites.get(random));
        xd = dx;
        yd = dy;
        zd = dz;
        lifetime = life;
        this.strength = strength;
        this.fromSize = fromSize;
        this.toSize = toSize;
        this.wobble = wobble;
        this.drag = drag;
        phase = random.nextFloat() * Mth.TWO_PI;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        hasPhysics = false;
        alpha = 0;
    }

    @Override
    public void tick() {
        xo = x;
        yo = y;
        zo = z;
        oRoll = roll;
        if (age++ >= lifetime) {
            remove();
            return;
        }
        float side = wobble * Mth.sin(age * 0.35F + phase);
        move(xd + side, yd, zd + side * 0.6F);
        xd *= drag;
        yd *= drag;
        zd *= drag;
        float f = age / (float) lifetime;
        alpha = strength * Mth.clamp(f * 4, 0, 1) * Mth.clamp((1 - f) * 2.5F, 0, 1);
    }

    @Override
    public float getQuadSize(float partial) {
        return Mth.lerp((age + partial) / lifetime, fromSize, toSize);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    /** Wide, flat-lying, faint and slow: lies in the hollows for ten seconds or more. */
    static ParticleProvider<SimpleParticleType> fog(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz, random) -> {
            MoodParticle fog = new MoodParticle(level, x, y, z, dx + (random.nextDouble() - 0.5) * 0.012, 0, dz + (random.nextDouble() - 0.5) * 0.012,
                    sprites, random, 220 + random.nextInt(140), 0.16F, 3F, 5F, 0, 1);
            fog.setColor(0.93F, 0.95F, 0.97F);
            fog.roll = fog.oRoll = 0;          // lies flat
            return fog;
        };
    }

    /** Barely there: a pale waver rising off hot ground. */
    static ParticleProvider<SimpleParticleType> shimmer(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz, random) -> {
            MoodParticle air = new MoodParticle(level, x, y, z, 0, 0.012 + random.nextDouble() * 0.01, 0, sprites, random,
                    40 + random.nextInt(30), 0.07F + random.nextFloat() * 0.03F, 1.1F, 1.5F, 0.006F, 1);
            air.setColor(1, 0.97F, 0.9F);
            air.roll = air.oRoll = 0;
            return air;
        };
    }

    /** Dust in a whirl: given its speed by the dust devil, it slows and settles. Its colour is the land's ({@link Moods#dust}). */
    static ParticleProvider<SimpleParticleType> dust(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz, random) -> {
            MoodParticle dust = new MoodParticle(level, x, y, z, dx, dy, dz, sprites, random, 30 + random.nextInt(20), 0.6F,
                    0.35F + random.nextFloat() * 0.3F, 0.9F + random.nextFloat() * 0.5F, 0, 0.94F);
            float shade = 0.9F + random.nextFloat() * 0.15F;
            dust.setColor(Moods.dust[0] * shade, Moods.dust[1] * shade, Moods.dust[2] * shade);
            return dust;
        };
    }
}
