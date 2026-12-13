package com.xdenside.dinosaurs.client.journal;

import com.xdenside.dinosaurs.registry.ModItems;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** A new note in the journal. */
final class JournalToast implements Toast {
    private static final Identifier BACKGROUND = Identifier.withDefaultNamespace("toast/recipe");
    private static final long TIME = 4500;

    private final Component title;
    private final Component line;
    private final ItemStack icon = new ItemStack(ModItems.FIELD_JOURNAL.get());
    private Visibility wanted = Visibility.SHOW;

    JournalToast(Component title, Component line) {
        this.title = title;
        this.line = line;
    }

    @Override
    public Visibility getWantedVisibility() {
        return wanted;
    }

    @Override
    public void update(ToastManager manager, long visibleFor) {
        wanted = visibleFor < TIME * manager.getNotificationDisplayTimeMultiplier() ? Visibility.SHOW : Visibility.HIDE;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long visibleFor) {
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, 0, 0, width(), height());
        graphics.item(icon, 8, 8);
        graphics.text(font, title, 30, 7, 0xFF6B2E1C, false);
        graphics.text(font, line, 30, 18, 0xFF2E2018, false);
    }
}
