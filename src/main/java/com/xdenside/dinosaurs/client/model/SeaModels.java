package com.xdenside.dinosaurs.client.model;

import static com.xdenside.dinosaurs.client.model.Motion.curve;
import static com.xdenside.dinosaurs.client.model.Motion.rad;

import com.xdenside.dinosaurs.client.renderer.HeavyRenderState;
import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * Movement for the animals of the sea. The whole body tips with the way it swims (s.xRot); s.gait counts strokes,
 * s.stride is how fast it goes and s.stalk is 1 when it lies on land.
 */
public final class SeaModels {
    private SeaModels() {}

    /** A flipper and its bending outer half; the right one turns the other way round z. */
    private record Flipper(ModelPart base, ModelPart tip, float side) {
        static Flipper of(ModelPart body, String name, float side) {
            ModelPart base = body.getChild(name);
            return new Flipper(base, base.getChild(name + "_tip"), side);
        }

        /** beat 1 = flipper up, -1 = down; sweep turns it forward (+) or back. */
        void pose(float beat, float bend, float sweep) {
            base.zRot += side * beat;
            tip.zRot += side * bend;
            base.yRot += side * sweep;
        }
    }

    /**
     * The Plesiosaurus "flies" under water: front and back flippers beat in turn, the long neck reaches ahead and sways a
     * little, and the head looks about for fish.
     */
    public static final class Plesiosaurus extends EntityModel<HeavyRenderState> {
        private final ModelPart body;
        private final ModelPart[] neck = new ModelPart[5];
        private final ModelPart head;
        private final ModelPart jaw;
        private final ModelPart saddle;
        private final ModelPart[] tail = new ModelPart[4];
        private final Flipper[] flippers;

        public Plesiosaurus(ModelPart baked) {
            super(baked);
            body = baked.getChild("root").getChild("body");
            ModelPart parent = body;
            for (int i = 0; i < neck.length; i++) {
                parent = neck[i] = parent.getChild("neck" + (i + 1));
            }
            head = parent.getChild("head");
            jaw = head.getChild("jaw");
            saddle = body.getChild("saddle");
            parent = body;
            for (int i = 0; i < tail.length; i++) {
                parent = tail[i] = parent.getChild("tail" + (i + 1));
            }
            flippers = new Flipper[] {Flipper.of(body, "left_front", 1), Flipper.of(body, "right_front", -1),
                    Flipper.of(body, "left_back", 1), Flipper.of(body, "right_back", -1)};
        }

        public static LayerDefinition createBodyLayer() {
            return PlesiosaurusGeometry.create();
        }

        @Override
        public void setupAnim(HeavyRenderState s) {
            super.setupAnim(s);
            float age = s.ageInTicks;
            float stroke = s.gait * Mth.TWO_PI;
            float swim = s.stride;
            float land = s.stalk;
            float water = 1 - land;
            saddle.visible = s.saddled;

            body.xRot += rad(s.xRot) * water;
            body.y += Mth.sin(stroke) * 0.8F * water;
            body.zRot += s.turn * rad(2.2F) * water;
            for (int i = 0; i < 4; i++) {
                Flipper f = flippers[i];
                boolean front = i < 2;
                float phase = stroke + (front ? 0 : Mth.PI);       // front and back beat in turn
                float power = (0.3F + 0.5F * swim + 0.2F * s.run) * water;
                float beat = rad(front ? 20 : 15) * Mth.sin(phase) * power + rad(8) * Mth.sin(age * 0.05F + i) * (1 - swim) * water;
                float bend = rad(12) * Mth.sin(phase - 0.9F) * power;
                // On land they are spread flat and push in turn.
                float push = land * rad(18) * Mth.sin(s.gait * Mth.TWO_PI * 2 + (front ? 0 : Mth.PI)) * swim;
                f.pose(beat - land * rad(4), bend + land * rad(6), rad(10) * Mth.cos(phase) * power + push);
            }
            float yaw = Mth.clamp(s.yRot, -50, 50) * Mth.DEG_TO_RAD;
            for (int i = 0; i < neck.length; i++) {
                neck[i].yRot += yaw * 0.1F - s.turn * rad(1.4F) + Mth.sin(age * 0.04F - i * 0.6F) * rad(2.5F) * (1 - 0.5F * swim);
                neck[i].xRot += -rad(s.xRot) * 0.08F * water + Mth.sin(stroke - i * 0.5F) * rad(1.2F) * swim;
            }
            // Lifted off the sand when it lies on a beach.
            neck[0].xRot -= rad(12) * land;
            head.xRot += rad(12) * land;
            head.yRot += yaw * 0.25F;
            for (int i = 0; i < tail.length; i++) {
                tail[i].yRot += Mth.sin(stroke - 1 - i * 0.7F) * rad(3 + i * 2.5F) * (0.3F + swim) + s.turn * rad(1.5F);
            }
            jaw.xRot += Math.max(0, Mth.sin(age * 0.017F) - 0.85F) * Mth.sin(age * 0.6F) * 0.6F;
            if (s.action == Action.BITE) {
                float t = s.actionTime;
                float snap = curve(t, 0, 0, 4, 1, 7, 0.2F, 12, 0);
                jaw.xRot += rad(40) * curve(t, 0, 0, 3, 1, 6, 0);
                neck[3].xRot -= rad(8) * snap;
                neck[4].xRot += rad(8) * snap;
                head.xRot -= rad(10) * snap;
            }
        }
    }

    /** The Mosasaurus swims with its tail like a shark, the body bending behind the shoulders; the jaws gape when it strikes. */
    public static final class Mosasaurus extends EntityModel<HeavyRenderState> {
        private final ModelPart body;
        private final ModelPart neck;
        private final ModelPart head;
        private final ModelPart jaw;
        private final ModelPart[] tail = new ModelPart[5];
        private final ModelPart fluke;
        private final Flipper[] flippers;

        public Mosasaurus(ModelPart baked) {
            super(baked);
            body = baked.getChild("root").getChild("body");
            neck = body.getChild("neck");
            head = neck.getChild("head");
            jaw = head.getChild("jaw");
            ModelPart parent = body;
            for (int i = 0; i < tail.length; i++) {
                parent = tail[i] = parent.getChild("tail" + (i + 1));
            }
            fluke = parent.getChild("fluke");
            flippers = new Flipper[] {Flipper.of(body, "left_front", 1), Flipper.of(body, "right_front", -1),
                    Flipper.of(body, "left_back", 1), Flipper.of(body, "right_back", -1)};
        }

        public static LayerDefinition createBodyLayer() {
            return MosasaurusGeometry.create();
        }

        /** The Ichthyosaurus is built on the same bones. */
        public static LayerDefinition createIchthyosaurus() {
            return IchthyosaurusGeometry.create();
        }

        @Override
        public void setupAnim(HeavyRenderState s) {
            super.setupAnim(s);
            float age = s.ageInTicks;
            float beat = s.gait * Mth.TWO_PI;
            float swim = s.stride;
            float water = 1 - s.stalk;
            float strike = s.charge;

            body.xRot += rad(s.xRot) * water;
            float wave = (0.35F + 0.65F * swim + 0.6F * s.run) * water;
            body.yRot += Mth.sin(beat + 1.2F) * rad(2) * wave;
            neck.yRot -= Mth.sin(beat + 1.2F) * rad(2.5F) * wave;
            for (int i = 0; i < tail.length; i++) {
                float k = (i + 1) / (float) tail.length;
                tail[i].yRot += Mth.sin(beat - i * 0.75F) * rad(3 + 7 * k) * wave + s.turn * rad(1.2F + i * 0.6F);
                tail[i].xRot -= rad(s.xRot) * 0.04F * water;
            }
            fluke.yRot += Mth.sin(beat - 4.2F) * rad(14) * wave;
            for (int i = 0; i < 4; i++) {
                flippers[i].pose(Mth.sin(beat * 0.5F + i) * rad(8) * water - rad(10) * strike, Mth.sin(beat * 0.5F + i - 0.8F) * rad(6), rad(i < 2 ? 6 : 4) * Mth.cos(beat * 0.5F + i));
            }
            float yaw = Mth.clamp(s.yRot, -40, 40) * Mth.DEG_TO_RAD;
            neck.yRot += yaw * 0.3F;
            head.yRot += yaw * 0.3F;
            head.xRot += Mth.sin(age * 0.03F) * rad(1.5F);
            // Teeth bared while it closes in; the bite itself is quick.
            jaw.xRot += rad(22) * strike + rad(2) * Mth.sin(age * 0.05F);
            head.xRot -= rad(6) * strike;
            if (s.action == Action.BITE) {
                float t = s.actionTime;
                jaw.xRot += rad(30) * curve(t, 0, 0, 3, 1, 6, 1, 9, 0) - rad(22) * strike * curve(t, 5, 0, 9, 1, 20, 0);
                head.xRot -= rad(16) * curve(t, 0, 0, 3, 1, 8, 0);
                neck.xRot += rad(10) * curve(t, 4, 0, 8, 1, 16, 0);
                body.zRot += rad(18) * curve(t, 2, 0, 7, 1, 16, 0);       // a roll as it tears
            }
        }
    }

    /** The Archelon rows with its great front flippers, slowly, both together; the head pokes about. */
    public static final class Archelon extends EntityModel<HeavyRenderState> {
        private final ModelPart body;
        private final ModelPart neck;
        private final ModelPart head;
        private final ModelPart jaw;
        private final Flipper[] flippers;

        public Archelon(ModelPart baked) {
            super(baked);
            body = baked.getChild("root").getChild("body");
            neck = body.getChild("neck");
            head = neck.getChild("head");
            jaw = head.getChild("jaw");
            flippers = new Flipper[] {Flipper.of(body, "left_front", 1), Flipper.of(body, "right_front", -1),
                    Flipper.of(body, "left_back", 1), Flipper.of(body, "right_back", -1)};
        }

        public static LayerDefinition createBodyLayer() {
            return ArchelonGeometry.create();
        }

        @Override
        public void setupAnim(HeavyRenderState s) {
            super.setupAnim(s);
            float age = s.ageInTicks;
            float stroke = s.gait * Mth.TWO_PI;
            float water = 1 - s.stalk;
            float power = (0.35F + 0.65F * s.stride) * water;
            body.xRot += rad(s.xRot) * 0.6F * water;
            body.y += Mth.sin(stroke) * 0.5F * water;
            body.zRot += s.turn * rad(1.5F) * water;
            for (int i = 0; i < 4; i++) {
                boolean front = i < 2;
                float beat = rad(front ? 28 : 10) * Mth.sin(stroke + (front ? 0 : 1.2F)) * power;
                float sweep = rad(front ? 18 : 8) * Mth.cos(stroke + (front ? 0 : 1.2F)) * power;
                flippers[i].pose(beat - rad(6) * s.stalk, rad(10) * Mth.sin(stroke - 0.8F) * power, sweep);
            }
            float yaw = Mth.clamp(s.yRot, -40, 40) * Mth.DEG_TO_RAD;
            neck.yRot += yaw * 0.4F + Mth.sin(age * 0.03F) * rad(4);
            head.yRot += yaw * 0.3F;
            head.xRot += Mth.sin(age * 0.04F) * rad(4);
            jaw.xRot += Math.max(0, Mth.sin(age * 0.02F) - 0.8F) * 1.4F;
        }
    }
}
