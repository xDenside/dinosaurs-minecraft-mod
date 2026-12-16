package com.xdenside.dinosaurs.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.xdenside.dinosaurs.DinosaursMod;
import java.util.Map;
import java.util.Optional;
import java.util.OptionalDouble;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector4f;

/**
 * Northern lights over the snow: a few slow curtains low in the northern sky, green at their foot, teal above and a breath of
 * purple at the very top, streaked from top to bottom. They come out once the stars do, hide behind any cloud of rain or snow,
 * and fade in as you walk into the cold lands; in the conifer belt they are faint. Drawn right after the sky, so every hill,
 * tree and cloud stands in front of them.
 */
public final class Aurora {
    /** How bright they are in each cold land, at most. Everywhere else they are not there. */
    private static final Map<String, Float> LANDS = Map.of(
            "ice_sheet", 1F, "snowfields", 1F, "snow_forest", 0.9F, "misty_peaks", 0.55F, "mountain_lake", 0.45F, "conifer_valleys", 0.28F);
    private static final float DISTANCE = 100;
    private static final int COLUMNS = 150;

    /** Without depth, like the sunset glow; light adds to the sky behind it. */
    private static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GLOBALS_SNIPPET)
            .withBindGroupLayout(BindGroupLayouts.PROJECTION)
            .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
            .withLocation(DinosaursMod.id("pipeline/aurora"))
            .withVertexShader("core/position_color")
            .withFragmentShader("core/position_color")
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.QUADS)
            .build();

    /** The curtains: middle of their arc (degrees east of north), how wide, how high their foot, how tall, how bright, a seed. */
    private static final float[][] CURTAINS = {
            {-18, 62, 24, 26, 1.0F, 0.3F},
            {14, 54, 31, 20, 0.75F, 2.1F},
            {-46, 40, 20, 16, 0.55F, 4.7F},
            {40, 44, 18, 22, 0.6F, 6.2F},
    };

    private static float strength;
    private static float wanted;
    private static ByteBufferBuilder bytes;
    private static GpuBuffer vertices;

    private Aurora() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterRenderPipelinesEvent.class, event -> event.registerPipeline(PIPELINE));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.AfterSky.class, Aurora::render);
    }

    /** Fades over a quarter of a minute as the land changes under you. */
    private static void tick(Minecraft mc) {
        ClientLevel level = mc.level;
        if (level == null || mc.player == null || level.dimension() != Level.OVERWORLD) {
            strength = wanted = 0;
            return;
        }
        if (level.getGameTime() % 20 == 0) {
            var biome = level.getBiome(mc.player.blockPosition()).unwrapKey();
            wanted = biome.filter(key -> key.identifier().getNamespace().equals(DinosaursMod.MOD_ID))
                    .map(key -> LANDS.getOrDefault(key.identifier().getPath(), 0F)).orElse(0F);
        }
        strength = Mth.approach(strength, wanted, 0.004F);
    }

    private static void render(RenderLevelStageEvent.AfterSky event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || strength <= 0.001F) {
            return;
        }
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        float night = Mth.clamp(mc.gameRenderer.mainCamera().attributeProbe().getValue(EnvironmentAttributes.STAR_BRIGHTNESS, partial) * 2.2F - 0.1F, 0, 1);
        float clear = 1 - level.getRainLevel(partial);
        float bright = strength * night * clear * clear;
        if (bright <= 0.005F) {
            return;
        }
        float time = (level.getGameTime() % 2_400_000 + partial) / 20F;
        if (bytes == null) {
            bytes = new ByteBufferBuilder(COLUMNS * CURTAINS.length * 5 * 4 * DefaultVertexFormat.POSITION_COLOR.getVertexSize());
        }
        BufferBuilder builder = new BufferBuilder(bytes, PrimitiveTopology.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (float[] curtain : CURTAINS) {
            curtain(builder, curtain, time, bright);
        }
        try (MeshData mesh = builder.build()) {
            if (mesh == null) {
                return;
            }
            var data = mesh.vertexBuffer();
            int size = data.remaining();
            if (vertices == null || vertices.size() < size) {
                if (vertices != null) {
                    vertices.close();
                }
                vertices = RenderSystem.getDevice().createBuffer(() -> "Aurora", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, Math.max(size, 256 * 1024));
            }
            var encoder = RenderSystem.getDevice().createCommandEncoder();
            encoder.writeToBuffer(vertices.slice(0, size), data);
            int indices = mesh.drawState().indexCount();
            RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(PrimitiveTopology.QUADS);
            GpuBuffer indexBuffer = quads.getBuffer(indices);
            var target = mc.gameRenderer.mainRenderTarget();
            var transforms = RenderSystem.getDynamicUniforms().writeTransform(new Matrix4f(event.getModelViewMatrix()), new Vector4f(1, 1, 1, 1));
            try (RenderPass pass = encoder.createRenderPass(() -> "Aurora", target.getColorTextureView(), Optional.empty(), target.getDepthTextureView(), OptionalDouble.empty())) {
                pass.setPipeline(RenderSystem.getCompiledPipeline(PIPELINE));
                RenderSystem.bindDefaultUniforms(pass);
                pass.setUniform("DynamicTransforms", transforms);
                pass.setVertexBuffer(0, vertices.slice(0, size));
                pass.setIndexBuffer(indexBuffer, quads.type());
                pass.drawIndexed(indices, 1, 0, 0, 0);
            }
        }
    }

    /** One curtain: thin columns side by side, each a strip from just under its foot to its fading top. */
    private static void curtain(BufferBuilder out, float[] c, float time, float bright) {
        float middle = c[0], wide = c[1], foot = c[2], tall = c[3], glow = c[4] * bright, seed = c[5];
        float drift = time * 0.012F;
        float[] prev = null;
        for (int i = 0; i <= COLUMNS; i++) {
            float u = i / (float) COLUMNS;                               // 0..1 along the curtain
            float across = u * 2 - 1;
            // Ends thin out, so no curtain has an edge.
            float ends = Mth.clamp((1 - Math.abs(across)) * 3.2F, 0, 1);
            ends = ends * ends * (3 - 2 * ends);
            // The curtain swings slowly north and south (seen as up and down) and sways along its length.
            float azimuth = middle + across * wide * 0.5F + 4 * Mth.sin(u * 3.1F + drift * 1.7F + seed);
            float base = foot + 5.5F * Mth.sin(u * 4.3F + drift * 2.3F + seed) + 2.2F * Mth.sin(u * 11.7F - drift * 3.1F + seed * 2);
            float height = tall * (0.75F + 0.25F * Mth.sin(u * 6.1F + drift * 1.3F + seed * 3));
            // Rays: bright and dark streaks that slide slowly along the curtain.
            float rays = 0.55F + 0.25F * Mth.sin(u * 61 + drift * 9 + seed) + 0.15F * Mth.sin(u * 137 - drift * 14 + seed * 5)
                    + 0.12F * Mth.sin(u * 23 + drift * 4);
            // Where the curtain folds towards you it looks brighter.
            float fold = 0.75F + 0.35F * Math.abs(Mth.cos(u * 4.3F + drift * 2.3F + seed));
            float pulse = 0.85F + 0.15F * Mth.sin(time * 0.21F + seed * 4 + u * 2);
            float a = Mth.clamp(rays, 0, 1.1F) * fold * pulse * ends * glow;
            float[] column = {azimuth, base, height, a, u};
            if (prev != null) {
                strip(out, prev, column);
            }
            prev = column;
        }
    }

    /** Five bands from the foot up: a soft lower edge, the bright green foot, teal, a purple fringe and its fading top. */
    private static void strip(BufferBuilder out, float[] l, float[] r) {
        float[] heights = {-1.4F, 0, 0.16F, 0.5F, 0.78F, 1};
        // r, g, b, alpha share
        float[][] colours = {
                {40, 255, 120, 0},
                {80, 255, 150, 0.5F},
                {60, 245, 175, 0.34F},
                {55, 205, 195, 0.15F},
                {140, 100, 225, 0.08F},
                {170, 80, 230, 0},
        };
        for (int k = 0; k < heights.length - 1; k++) {
            vertex(out, l, heights[k], colours[k]);
            vertex(out, r, heights[k], colours[k]);
            vertex(out, r, heights[k + 1], colours[k + 1]);
            vertex(out, l, heights[k + 1], colours[k + 1]);
        }
    }

    private static void vertex(BufferBuilder out, float[] column, float share, float[] colour) {
        float elevation = column[1] + (share < 0 ? share : share * column[2]);
        float yaw = column[0] * Mth.DEG_TO_RAD;
        float pitch = elevation * Mth.DEG_TO_RAD;
        float flat = Mth.cos(pitch) * DISTANCE;
        // North is -Z, east is +X.
        out.addVertex(Mth.sin(yaw) * flat, Mth.sin(pitch) * DISTANCE, -Mth.cos(yaw) * flat)
                .setColor((int) colour[0], (int) colour[1], (int) colour[2], (int) (255 * Mth.clamp(colour[3] * column[3], 0, 1)));
    }
}
