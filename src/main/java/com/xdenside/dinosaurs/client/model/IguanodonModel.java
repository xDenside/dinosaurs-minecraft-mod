package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Iguanodon walks on its hind legs and goes down onto its hands to graze and drink. A stab (GORE) rears up a little
 * and drives one thumb spike forward; the rider's stamp (STOMP) rears right up and comes down.
 */
public class IguanodonModel extends BipedModel {
    public static final Kind KIND = new Kind(IguanodonGeometry::create, 1, 36, 15, 14, 9, 3, 12, -18, 0.8F);

    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftFore;
    private final ModelPart rightFore;

    public IguanodonModel(ModelPart baked) {
        super(baked, KIND);
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftFore = leftArm.getChild("left_forearm");
        rightFore = rightArm.getChild("right_forearm");
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        Action action = s.action;
        boolean own = action == Action.GORE || action == Action.STOMP || action == Action.WARN;
        if (own) {
            s.action = Action.NONE;
        }
        super.setupAnim(s);
        s.action = action;
        float t = s.actionTime;
        switch (action) {
            case GRAZE, DRINK -> {      // down on all fours: the hands go to the ground ahead of it
                float down = action == Action.GRAZE ? curve(t, 0, 0, 10, 1, 96, 1, 110, 0) : curve(t, 0, 0, 14, 1, 104, 1, 118, 0);
                hips.xRot += rad(10) * down;
                hips.y += 2 * down;
                both(-rad(22) * down, rad(26) * down);
            }
            case GORE -> {              // up a little, then one thumb spike driven forward
                float wind = curve(t, 0, 0, 5, 1, 8, 1, 11, 0);
                float stab = curve(t, 6, 0, 9, 1, 13, 1, 18, 0);
                hips.xRot -= rad(10) * wind - rad(6) * stab;
                neck.xRot -= rad(8) * wind;
                rightArm.xRot += -rad(70) * wind - rad(30) * stab;
                rightFore.xRot += rad(30) * stab;
                leftArm.xRot -= rad(20) * wind;
                head.xRot += rad(8) * stab;
            }
            case WARN -> {              // up tall, spikes out
                float up = curve(t, 0, 0, 8, 1, 38, 1, 48, 0);
                hips.xRot -= rad(12) * up;
                neck.xRot -= rad(8) * up;
                both(-rad(45) * up, rad(20) * up);
                leftArm.zRot -= rad(30) * up;
                rightArm.zRot += rad(30) * up;
                head.zRot += Mth.sin(t * 0.7F) * 0.06F * up;
            }
            case STOMP -> {             // rears right up and comes down hard
                float rear = curve(t, 0, 0, 22, 1, 30, 1, 35, 0);
                hips.xRot -= rad(26) * rear;
                hips.y -= 4 * rear;
                both(-rad(80) * rear, -rad(10) * rear);
                neck.xRot -= rad(10) * rear;
            }
            default -> {}
        }
    }

    private void both(float arm, float elbow) {
        leftArm.xRot += arm;
        rightArm.xRot += arm;
        leftFore.xRot += elbow;
        rightFore.xRot += elbow;
    }
}
