package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

/**
 * The Therizinosaurus walks like the other two-legged animals; its own moves are the long arms. Browsing (GRAZE) it
 * reaches up and hooks a branch down to its beak, a swipe (GORE) rears up and brings both sets of claws through, a
 * warning (WARN) is up tall with the arms spread, and the rider's stamp (STOMP) rears right up and comes down.
 */
public class TherizinosaurusModel extends BipedModel {
    public static final Kind KIND = new Kind(TherizinosaurusGeometry::create, 1, 40, 17, 16, 8, 3, 12, -18, 0.7F);

    private final ModelPart leftArm;
    private final ModelPart rightArm;
    private final ModelPart leftFore;
    private final ModelPart rightFore;
    private final ModelPart leftHand;
    private final ModelPart rightHand;
    private final ModelPart jaw;

    public TherizinosaurusModel(ModelPart baked) {
        super(baked, KIND);
        leftArm = chest.getChild("left_arm");
        rightArm = chest.getChild("right_arm");
        leftFore = leftArm.getChild("left_forearm");
        rightFore = rightArm.getChild("right_forearm");
        leftHand = leftFore.getChild("left_hand");
        rightHand = rightFore.getChild("right_hand");
        jaw = head.getChild("jaw");
    }

    @Override
    public void setupAnim(HeavyRenderState s) {
        Action action = s.action;
        boolean own = action == Action.GRAZE || action == Action.GORE || action == Action.WARN || action == Action.STOMP;
        if (own) {
            s.action = Action.NONE;
        }
        super.setupAnim(s);
        s.action = action;
        float t = s.actionTime;
        float age = s.ageInTicks;
        // The arms hang loose and sway a little with each step.
        float sway = Mth.sin(s.gait * Mth.TWO_PI) * 0.08F * s.stride;
        leftFore.xRot += sway;
        rightFore.xRot -= sway;
        if (!own) {
            return;
        }
        switch (action) {
            case GRAZE -> {          // reach up, hook the branch, pull it down to the beak, chew
                float up = curve(t, 0, 0, 14, 1, 94, 1, 110, 0);
                float pull = Math.max(0, Mth.sin((t - 14) * 0.11F)) * up;
                hips.xRot -= rad(10) * up;
                neck.xRot -= rad(16) * up;
                head.xRot += rad(10) * up + rad(8) * pull;
                arms(-rad(115) * up + rad(30) * pull, rad(20) * up, -rad(30) * up + rad(20) * pull, rad(10) * up);
                rightArm.xRot += rad(14) * up * Mth.sin(t * 0.11F + 1.6F);
                jaw.xRot += rad(10) * Math.max(0, Mth.sin(age * 0.6F)) * pull;
            }
            case GORE -> {           // up and back, then both sets of claws down through whatever is in front
                float wind = curve(t, 0, 0, 6, 1, 8, 1, 11, 0);
                float swipe = curve(t, 7, 0, 10, 1, 15, 1, 20, 0);
                hips.xRot -= rad(16) * wind - rad(8) * swipe;
                neck.xRot -= rad(10) * wind;
                arms(-rad(140) * wind + rad(25) * swipe, rad(35) * wind, rad(30) * swipe, -rad(30) * swipe);
                head.xRot += rad(12) * swipe;
            }
            case WARN -> {           // up tall, arms spread wide, beak open
                float up = curve(t, 0, 0, 8, 1, 38, 1, 48, 0);
                hips.xRot -= rad(12) * up;
                neck.xRot -= rad(8) * up;
                arms(-rad(50) * up, rad(70) * up, -rad(20) * up, 0);
                jaw.xRot += rad(28) * curve(t, 4, 0, 10, 1, 34, 0.7F, 44, 0);
                head.zRot += Mth.sin(t * 0.7F) * 0.06F * up;
            }
            case STOMP -> {          // rears right up and comes down hard
                float rear = curve(t, 0, 0, 22, 1, 30, 1, 35, 0);
                hips.xRot -= rad(26) * rear;
                hips.y -= 4 * rear;
                arms(-rad(100) * rear, rad(40) * rear, -rad(20) * rear, 0);
                neck.xRot -= rad(10) * rear;
            }
            default -> {}
        }
    }

    /** Both arms the same way: raise forward, spread to the sides, bend at the elbow, bend at the wrist. */
    private void arms(float raise, float spread, float elbow, float wrist) {
        leftArm.xRot += raise;
        rightArm.xRot += raise;
        leftArm.zRot -= spread;
        rightArm.zRot += spread;
        leftFore.xRot += elbow;
        rightFore.xRot += elbow;
        leftHand.xRot += wrist;
        rightHand.xRot += wrist;
    }
}
