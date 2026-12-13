package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.survival.Warmth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Frost or a warm haze at the edge of the view, and a small mark beside the hotbar. Nothing at all while it is comfortable. */
public final class WarmthOverlay {
    private static final Identifier FROST = Identifier.withDefaultNamespace("textures/misc/powder_snow_outline.png");
    private static final Identifier HAZE = DinosaursMod.id("textures/gui/heat_haze.png");
    private static final Identifier MARKS = DinosaursMod.id("textures/gui/warmth.png");

    private static float shown;

    private WarmthOverlay() {}

    public static void register(IEventBus modBus) {
        modBus.addListener(RegisterGuiLayersEvent.class, event -> {
            event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, DinosaursMod.id("warmth_edge"), (graphics, delta) -> edge(graphics));
            event.registerAbove(VanillaGuiLayers.HOTBAR, DinosaursMod.id("warmth_mark"), (graphics, delta) -> mark(graphics));
        });
    }

    private static void edge(GuiGraphicsExtractor graphics) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        float now = Warmth.of(player);
        shown = Math.abs(now - shown) > 0.5F ? now : Mth.lerp(0.04F, shown, now);
        float strength = Mth.clamp((Math.abs(shown) - Warmth.NOTICE * 0.8F) / 0.8F, 0, 1);
        if (strength > 0) {
            int width = graphics.guiWidth();
            int height = graphics.guiHeight();
            graphics.blit(RenderPipelines.GUI_TEXTURED, shown < 0 ? FROST : HAZE, 0, 0, 0, 0, width, height, width, height, ARGB.white(strength * (shown < 0 ? 0.5F : 0.7F)));
        }
    }

    private static void mark(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || Math.abs(Warmth.of(mc.player)) < Warmth.NOTICE) {
            return;
        }
        float now = Warmth.of(mc.player);
        boolean hard = Math.abs(now) > Warmth.HARD;
        int bob = hard && mc.player.tickCount / 10 % 2 == 0 ? 1 : 0;
        graphics.blit(RenderPipelines.GUI_TEXTURED, MARKS, graphics.guiWidth() / 2 + 97, graphics.guiHeight() - 18 - bob, now < 0 ? 0 : 16, hard ? 16 : 0, 16, 16, 32, 32);
    }
}
