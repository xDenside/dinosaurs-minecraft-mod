package com.xdenside.dinosaurs.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/** Things that hang in the air: mist, volcano smoke and pollen. Each fades in, drifts, grows and fades out. */
public final class AirParticle extends SingleQuadParticle {
    private final float strength;
    private final float fromSize;
    private final float toSize;
    private final float spin;

    private AirParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, RandomSource random,
                        int life, float strength, float fromSize, float toSize, float shade) {
        super(level, x, y, z, sprites.get(random));
        xd = dx;
        yd = dy;
        zd = dz;
        lifetime = life;
        this.strength = strength;
        this.fromSize = fromSize;
        this.toSize = toSize;
        spin = (random.nextFloat() - 0.5F) * 0.01F;
        roll = oRoll = random.nextFloat() * Mth.TWO_PI;
        hasPhysics = false;
        setColor(shade, shade, shade);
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
        move(xd, yd, zd);
        roll += spin;
        float f = age / (float) lifetime;
        alpha = strength * Mth.clamp(f * 5, 0, 1) * Mth.clamp((1 - f) * 2, 0, 1);
    }

    @Override
    public float getQuadSize(float partial) {
        return Mth.lerp((age + partial) / lifetime, fromSize, toSize);
    }

    @Override
    protected Layer getLayer() {
        return Layer.TRANSLUCENT;
    }

    public static ParticleProvider<SimpleParticleType> mist(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz, random) -> new AirParticle(level, x, y, z,
                dx + (random.nextDouble() - 0.5) * 0.02, dy, dz + (random.nextDouble() - 0.5) * 0.02, sprites, random,
                130 + random.nextInt(90), 0.16F, 2.2F, 5.5F, 0.97F);
    }

    /** Leans with the wind; the lower part glows a little from the lava. */
    public static ParticleProvider<SimpleParticleType> volcanoSmoke(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz, random) -> {
            float shade = 0.28F + random.nextFloat() * 0.16F;
            AirParticle puff = new AirParticle(level, x, y, z, dx + (random.nextDouble() - 0.5) * 0.04, dy + random.nextDouble() * 0.06,
                    dz + (random.nextDouble() - 0.5) * 0.04, sprites, random, 560 + random.nextInt(200), 0.85F, 8, 38, shade);
            puff.setColor(shade * 1.12F, shade, shade * 0.94F);
            return puff;
        };
    }

    public static ParticleProvider<SimpleParticleType> pollen(SpriteSet sprites) {
        return (type, level, x, y, z, dx, dy, dz, random) -> {
            AirParticle mote = new AirParticle(level, x, y, z, (random.nextDouble() - 0.5) * 0.02, (random.nextDouble() - 0.6) * 0.008,
                    (random.nextDouble() - 0.5) * 0.02, sprites, random, 140 + random.nextInt(120), 0.75F, 0.035F, 0.045F, 1);
            mote.setColor(1, 0.95F, 0.68F);
            return mote;
        };
    }
}
