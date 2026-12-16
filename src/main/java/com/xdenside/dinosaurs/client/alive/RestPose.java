package com.xdenside.dinosaurs.client.alive;

import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/**
 * A herd animal lying down for the night (the server puts it in {@link Pose#SITTING}, see {@code alive/HerdNights}): the body
 * sinks until the belly is on the ground and the legs fold away under it, out of sight. It goes down over a second and a half
 * and gets up a little quicker.
 */
public final class RestPose {
    /** How far a grown one sinks, in blocks: about the length of its legs. */
    private static final Map<DinosaurSpecies, Float> DEPTH = Map.of(
            Species.PARASAUROLOPHUS, 1.45F, Species.TRICERATOPS, 1.05F, Species.PACHYRHINOSAURUS, 1.0F, Species.PROTOCERATOPS, 0.42F,
            Species.STEGOSAURUS, 1.2F, Species.ANKYLOSAURUS, 0.55F, Species.GALLIMIMUS, 1.35F);

    private static final Map<HeavyDinosaurEntity, float[]> LYING = new WeakHashMap<>();

    private RestPose() {}

    /** Blocks (at adult size) the body is lowered right now. */
    public static float depth(HeavyDinosaurEntity dino, float partialTicks) {
        boolean down = dino.getPose() == Pose.SITTING && dino.isAlive();
        float[] state = LYING.get(dino);
        if (state == null) {
            if (!down) {
                return 0;
            }
            state = new float[] {0, dino.tickCount + partialTicks};
            LYING.put(dino, state);
        }
        float now = dino.tickCount + partialTicks;
        float passed = Mth.clamp(now - state[1], 0, 10);
        state[1] = now;
        state[0] = Mth.clamp(state[0] + (down ? passed / 30 : -passed / 18), 0, 1);
        if (state[0] == 0 && !down) {
            LYING.remove(dino);
            return 0;
        }
        float f = state[0];
        return f * f * (3 - 2 * f) * DEPTH.getOrDefault(dino.species(), dino.getBbHeight() / Math.max(0.1F, dino.getScale()) * 0.3F);
    }
}
