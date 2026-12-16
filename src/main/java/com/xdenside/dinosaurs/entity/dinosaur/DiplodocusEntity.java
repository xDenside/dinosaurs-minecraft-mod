package com.xdenside.dinosaurs.entity.dinosaur;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * The Diplodocus: a herd that never settles. The leader keeps one heading across the land, turning aside at rivers and cliffs,
 * and the rest follow, grazing as they go. Ridden, two sit one behind the other; the jump key rears it up on its hind legs
 * and the attack key cracks the tail behind it.
 */
public class DiplodocusEntity extends MountEntity {
    /** Hips and body joint, in blocks, as in tools/dinos/diplodocus.py: it rears round its hips. */
    private static final double JOINT = 70 / 16.0;
    private static final double HIPS = -26 / 16.0;
    private static final double REAR = 32;

    private float heading;
    private int blocked;

    public DiplodocusEntity(EntityType<? extends DinosaurEntity> type, Level level) {
        super(type, level);
        heading = random.nextFloat() * 360;
    }

    @Override
    public @Nullable Vec3 journey() {
        return position().add(Vec3.directionFromRotation(0, heading).scale(48));
    }

    @Override
    public void journeyGoes(boolean open) {
        if (open) {
            blocked = 0;
            heading += random.nextFloat() * 16 - 8;      // a slow drift, never a straight line
        } else if (++blocked >= 2) {
            blocked = 0;
            heading += (random.nextBoolean() ? 1 : -1) * (60 + random.nextFloat() * 70);
        }
        heading = Mth.wrapDegrees(heading);
    }

    public float heading() {
        return heading;
    }

    public void setHeading(float heading) {
        this.heading = heading;
    }

    @Override
    protected boolean rooted() {
        return super.rooted() || action() == Action.STOMP;
    }

    /** Degrees its body is tipped up while it rears; DiplodocusModel moves the same way. */
    private double rearing() {
        int t = action() == Action.STOMP ? actionTicks() : 0;
        double f = t < 8 || t > 34 ? 0 : t < 25 ? (t - 8) / 17.0 : t < 29 ? 1 : (34 - t) / 5.0;
        return REAR * f * f * (3 - 2 * f);
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dimensions, float scale) {
        int seat = Mth.clamp(getPassengers().indexOf(passenger), 0, style.seats().length - 1);
        double bob = Math.sin(gait * Mth.TWO_PI * 2) * style.sway() * stride;
        double angle = rearing() * Mth.DEG_TO_RAD;
        double from = style.seats()[seat] - HIPS;
        double up = style.high() - JOINT;
        Vec3 at = new Vec3(0, JOINT + bob + from * Math.sin(angle) + up * Math.cos(angle), HIPS + from * Math.cos(angle) - up * Math.sin(angle));
        return at.scale(getScale()).yRot(-yBodyRot * Mth.DEG_TO_RAD);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putFloat("Heading", heading);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        heading = input.getFloatOr("Heading", heading);
    }
}
