package com.xdenside.dinosaurs.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.xdenside.dinosaurs.entity.dinosaur.CompanionEntity;
import com.xdenside.dinosaurs.network.NameDinosaur;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Asks what a dinosaur is called. Opens when a tame one is clicked with a blank name tag. */
public final class NameScreen extends Screen {
    private static final int WIDTH = 220;
    private static final int HEIGHT = 92;
    private static final List<String> IDEAS = List.of("Biscuit", "Pebble", "Mango", "Clover", "Boulder", "Pickle", "Waffles", "Thunder", "Maple", "Noodle",
            "Moss", "Truffle", "Button", "Ember", "Dumpling", "Fern", "Rocket", "Olive", "Bramble", "Tofu", "Ginger", "Comet", "Potato", "Juniper");

    private final CompanionEntity dino;
    private EditBox field;
    private Button done;

    private NameScreen(CompanionEntity dino) {
        super(Component.translatable("name.dinosaurs.title", dino.getType().getDescription()));
        this.dino = dino;
    }

    public static void open(CompanionEntity dino) {
        Minecraft.getInstance().gui.setScreen(new NameScreen(dino));
    }

    @Override
    protected void init() {
        int x = (width - WIDTH) / 2;
        int y = (height - HEIGHT) / 2;
        String before = field != null ? field.getValue() : dino.hasCustomName() ? dino.getCustomName().getString() : "";
        field = addRenderableWidget(new EditBox(font, x + 12, y + 30, WIDTH - 24, 20, getTitle()));
        field.setMaxLength(CompanionEntity.LONGEST_NAME);
        field.setValue(before);
        field.setResponder(text -> done.active = !text.isBlank());
        addRenderableWidget(Button.builder(Component.translatable("name.dinosaurs.idea"), button -> idea()).bounds(x + 12, y + 60, 96, 20).build());
        done = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button -> finish()).bounds(x + WIDTH - 108, y + 60, 96, 20).build());
        done.active = !before.isBlank();
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(field);
    }

    private void idea() {
        String next = field.getValue();
        while (next.equals(field.getValue())) {
            next = IDEAS.get(dino.getRandom().nextInt(IDEAS.size()));
        }
        field.setValue(next);
    }

    private void finish() {
        if (!field.getValue().isBlank()) {
            ClientPacketDistributor.sendToServer(new NameDinosaur(dino.getId(), field.getValue().strip()));
            onClose();
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_RETURN || event.key() == InputConstants.KEY_NUMPADENTER) {
            finish();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void tick() {
        if (!dino.isAlive()) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        int x = (width - WIDTH) / 2;
        int y = (height - HEIGHT) / 2;
        // The same leather and paper as the journal.
        graphics.fill(x - 4, y - 4, x + WIDTH + 4, y + HEIGHT + 4, 0xFF3A2419);
        graphics.fill(x - 3, y - 3, x + WIDTH + 3, y + HEIGHT + 3, 0xFF6B4127);
        graphics.fill(x, y, x + WIDTH, y + HEIGHT, 0xFFCDB184);
        graphics.fill(x + 1, y + 1, x + WIDTH - 1, y + HEIGHT - 1, 0xFFE7D2AA);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractRenderState(graphics, mouseX, mouseY, a);
        graphics.text(font, getTitle(), (width - font.width(getTitle())) / 2, (height - HEIGHT) / 2 + 13, 0xFF8C3420, false);
    }
}
