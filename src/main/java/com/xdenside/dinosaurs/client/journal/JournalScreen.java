package com.xdenside.dinosaurs.client.journal;

import com.xdenside.dinosaurs.DinosaursMod;
import com.xdenside.dinosaurs.entity.dinosaur.DinosaurSpecies;
import com.xdenside.dinosaurs.entity.dinosaur.Species;
import com.xdenside.dinosaurs.journal.JournalNotes;
import com.xdenside.dinosaurs.journal.Note;
import com.xdenside.dinosaurs.world.Bearing;
import com.xdenside.dinosaurs.world.site.Site;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * The open journal: contents, how to raise an animal, then two pages for each species. An animal nobody has seen is a
 * shadow on the paper, one that was seen is a sketch, and one that has been tamed is painted.
 */
public final class JournalScreen extends Screen {
    private static final List<DinosaurSpecies> ORDER = List.of(Species.TRICERATOPS, Species.PARASAUROLOPHUS, Species.ANKYLOSAURUS, Species.BRACHIOSAURUS, Species.DIPLODOCUS, Species.GALLIMIMUS,
            Species.STEGOSAURUS, Species.PACHYRHINOSAURUS, Species.PROTOCERATOPS, Species.PACHYCEPHALOSAURUS, Species.KENTROSAURUS, Species.IGUANODON, Species.THERIZINOSAURUS, Species.ARCHELON, Species.PLESIOSAURUS, Species.ICHTHYOSAURUS,
            Species.COMPSOGNATHUS, Species.OVIRAPTOR, Species.MICRORAPTOR, Species.TROODON, Species.VELOCIRAPTOR, Species.DEINONYCHUS, Species.DILOPHOSAURUS, Species.PTERANODON, Species.QUETZALCOATLUS, Species.BARYONYX, Species.CARNOTAURUS, Species.ALLOSAURUS,
            Species.NANUQSAURUS, Species.SARCOSUCHUS, Species.MOSASAURUS, Species.SPINOSAURUS, Species.TYRANNOSAURUS);
    private static final Identifier BOOK = DinosaursMod.id("textures/gui/journal/book.png");
    private static final int WIDTH = 320;
    private static final int HEIGHT = 208;
    private static final int PAGE = 130;         // width of the text
    private static final int LEFT = 17;
    private static final int RIGHT = 174;
    private static final int TOP = 15;
    private static final int LINE = 9;
    private static final int INK = 0xFF3A261A;
    private static final int RED = 0xFF8C3420;
    private static final int FADED = 0xFF8D7150;
    private static final int RULE = 0x66805F3C;
    private static final int FIRST = 5;          // spreads before the animals
    private static final int PLACES = FIRST + ORDER.size();    // after the animals
    private static final int LAST = PLACES + JournalNotes.PLACES.size() / 2;     // two places a spread; the last right page says how to find them
    /** Eight pixels a line while the contents fit; a little closer once the list would run into the page buttons. */
    private static final int ROW = ORDER.size() + 2 <= (HEIGHT - 14 - (TOP + 108)) / 8 + 20 ? 8 : 7;
    private static final int FOSSILS = 4;   // fossils and the old map
    private static final int LIST = TOP + 108;      // where the contents start on the left page; they go on at the top of the right one
    private static final int LIST_LEFT = (HEIGHT - 14 - LIST) / ROW;
    private static final int LIST_RIGHT = TOP + 2;

    private static int spread;

    private int x0;
    private int y0;
    private PageButton back;
    private PageButton forward;

    JournalScreen() {
        super(Component.translatable("item.dinosaurs.field_journal"));
    }

    static void turnTo(DinosaurSpecies species) {
        spread = FIRST + ORDER.indexOf(species);
    }

    static void turnTo(Site place) {
        spread = PLACES + JournalNotes.PLACES.indexOf(place) / 2;
    }

    static void turnToFossils() {
        spread = FOSSILS;
    }

    /** Opens the book at this spread; for pictures. */
    public static void open(int at) {
        spread = at;
        JournalClient.open();
    }

    @Override
    protected void init() {
        x0 = (width - WIDTH) / 2;
        y0 = (height - HEIGHT) / 2;
        back = addRenderableWidget(new PageButton(x0 + 14, y0 + 181, false, button -> turn(-1), true));
        forward = addRenderableWidget(new PageButton(x0 + WIDTH - 37, y0 + 181, true, button -> turn(1), true));
        turn(0);
    }

    private void turn(int by) {
        spread = Mth.clamp(spread + by, 0, LAST);
        back.visible = spread > 0;
        forward.visible = spread < LAST;
    }

    private void turnWithSound(int by) {
        int before = spread;
        turn(by);
        if (before != spread) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        turnWithSound(scrollY < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (JournalClient.KEY.matches(event) || minecraft.options.keyInventory.matches(event)) {
            onClose();
            return true;
        }
        if (minecraft.options.keyLeft.matches(event) || minecraft.options.keyRight.matches(event)) {
            turnWithSound(minecraft.options.keyRight.matches(event) ? 1 : -1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        int row = spread == 0 ? row(event.x(), event.y()) : -1;
        if (row >= 0) {
            turnWithSound(row < ORDER.size() ? FIRST + row : PLACES);
            return true;
        }
        return super.mouseClicked(event, twice);
    }

    /** The line of the contents under the mouse, or -1. */
    private int row(double x, double y) {
        boolean left = x >= x0 + LEFT && x < x0 + LEFT + PAGE;
        if (!left && !(x >= x0 + RIGHT && x < x0 + RIGHT + PAGE)) {
            return -1;
        }
        int row = left ? Mth.floor((y - y0 - LIST) / ROW) : LIST_LEFT + Mth.floor((y - y0 - LIST_RIGHT) / ROW);
        boolean inside = left ? row >= 0 && row < LIST_LEFT : row >= LIST_LEFT;
        return inside && row < ORDER.size() + 2 ? row : -1;
    }

    /** Page and height of a line of the contents. */
    private int rowX(int row) {
        return x0 + (row < LIST_LEFT ? LEFT : RIGHT);
    }

    private int rowY(int row) {
        return y0 + (row < LIST_LEFT ? LIST + row * ROW : LIST_RIGHT + (row - LIST_LEFT) * ROW);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        super.extractBackground(graphics, mouseX, mouseY, a);
        graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK, x0, y0, 0, 0, WIDTH, HEIGHT, 512, 256);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a) {
        JournalNotes notes = JournalClient.notes;
        switch (spread) {
            case 0 -> contents(graphics, notes, mouseX, mouseY);
            case 1 -> {
                int y = title(graphics, LEFT, say("care"));
                for (String part : new String[] {"egg", "warm", "feed"}) {
                    y = part(graphics, LEFT, y, part);
                }
                y = title(graphics, RIGHT, say("care.later"));
                for (String part : new String[] {"trust", "orders", "saddle"}) {
                    y = part(graphics, RIGHT, y, part);
                }
            }
            case 2 -> {
                int y = title(graphics, LEFT, say("home"));
                y = part(graphics, LEFT, y, "name");
                part(graphics, LEFT, y, "dye");
                y = title(graphics, RIGHT, say("home.build"));
                y = part(graphics, RIGHT, y, "trough");
                part(graphics, RIGHT, y, "bed");
            }
            case 3 -> {
                int y = title(graphics, LEFT, say("tools"));
                for (String part : new String[] {"hunt", "sling", "whistle"}) {
                    y = part(graphics, LEFT, y, part);
                }
                y = title(graphics, RIGHT, say("weather"));
                for (String part : new String[] {"cold", "hot", "trophies"}) {
                    y = part(graphics, RIGHT, y, part);
                }
            }
            case FOSSILS -> {
                fossils(graphics, notes, mouseX, mouseY);
                oldMap(graphics, notes);
            }
            default -> {
                if (spread >= PLACES) {
                    int i = (spread - PLACES) * 2;
                    place(graphics, notes, JournalNotes.PLACES.get(i), LEFT, mouseX, mouseY);
                    if (i + 1 < JournalNotes.PLACES.size()) {
                        place(graphics, notes, JournalNotes.PLACES.get(i + 1), RIGHT, mouseX, mouseY);
                    } else {
                        write(graphics, RIGHT, title(graphics, RIGHT, say("places.how.title")), say("places.how"), INK);
                    }
                } else {
                    animal(graphics, notes, ORDER.get(spread - FIRST), mouseX, mouseY);
                }
            }
        }
        super.extractRenderState(graphics, mouseX, mouseY, a);
    }

    // --- pages ------------------------------------------------------------------------------------------------------

    private void contents(GuiGraphicsExtractor graphics, JournalNotes notes, int mouseX, int mouseY) {
        int y = title(graphics, LEFT, getTitle());
        int found = ORDER.stream().mapToInt(notes::count).sum() + notes.places() + notes.fossils();
        int most = ORDER.stream().mapToInt(JournalNotes::most).sum() + JournalNotes.PLACES.size() + 1 + JournalNotes.SKULLS.size();
        y = write(graphics, LEFT, y, say("progress", found, most), FADED) + 5;
        heading(graphics, LEFT, y, say("next"));
        write(graphics, LEFT, y + 11, say("next." + next(notes), notes.othersSeen()), INK);

        heading(graphics, LEFT, LIST - 12, say("contents"));
        int over = row(mouseX, mouseY);
        for (int i = 0; i < ORDER.size(); i++) {
            DinosaurSpecies species = ORDER.get(i);
            int at = rowY(i);
            boolean seen = notes.has(species, Note.SEEN);
            graphics.text(font, seen ? name(species) : say("unknown"), rowX(i), at, over == i ? RED : seen ? INK : FADED, false);
            int x = rowX(i) + PAGE - JournalNotes.most(species) * 6;
            for (Note note : Note.values()) {
                if (note.fits(species)) {
                    boolean done = notes.has(species, note);
                    graphics.fill(x, at + 1, x + 4, at + 5, done ? RED : 0x55805F3C);
                    x += 6;
                }
            }
        }
        tally(graphics, ORDER.size(), say("places"), notes.places(), JournalNotes.PLACES.size(), over);
    }

    private void tally(GuiGraphicsExtractor graphics, int row, Component text, int found, int most, int over) {
        int at = rowY(row);
        graphics.text(font, text, rowX(row), at, over == row ? RED : INK, false);
        for (int i = 0; i < most; i++) {
            int x = rowX(row) + PAGE - (most - i) * 6;
            graphics.fill(x, at + 1, x + 4, at + 5, i < found ? RED : 0x55805F3C);
        }
    }

    /** What to try next, so that nobody has to look anything up. */
    private static String next(JournalNotes notes) {
        boolean king = notes.has(Species.TYRANNOSAURUS, Note.NEST);
        if (notes.othersSeen() == 0) {
            return "look";
        }
        if (!notes.any(Note.FRIEND)) {
            return "friend";
        }
        if (!notes.any(Note.RIDDEN)) {
            return "ride";
        }
        if (notes.places() == 0 && JournalNotes.PLACES.stream().noneMatch(place -> notes.leads().containsKey(JournalNotes.key(place)))) {
            return "high";
        }
        if (notes.othersSeen() < JournalNotes.KING_NEEDS) {
            return "see";
        }
        if (!king) {
            return "lair";
        }
        if (notes.has(Species.TYRANNOSAURUS, Note.RIDDEN) && notes.places() < JournalNotes.PLACES.size()) {
            return "places";
        }
        return notes.has(Species.TYRANNOSAURUS, Note.RIDDEN) ? ORDER.stream().allMatch(species -> notes.count(species) == JournalNotes.most(species)) ? "done" : "rest"
                : notes.has(Species.TYRANNOSAURUS, Note.FRIEND) ? "raise" : "egg";
    }

    private void animal(GuiGraphicsExtractor graphics, JournalNotes notes, DinosaurSpecies species, int mouseX, int mouseY) {
        boolean seen = notes.has(species, Note.SEEN);
        boolean tame = notes.has(species, Note.FRIEND);
        String id = species.id();
        int y = title(graphics, LEFT, seen ? name(species) : say("unknown"));
        picture(graphics, id, tame ? "painted" : seen ? "sketch" : "shape", LEFT + 1, y);
        JournalNotes.Entry photo = notes.entries().get(com.xdenside.dinosaurs.journal.FieldJournal.photoKey(species));
        if (photo != null) {        // a little red stamp in the corner of the picture
            Component stamp = say("photo");
            int sx = x0 + LEFT + PAGE - font.width(stamp) - 4;
            graphics.text(font, stamp, sx, y0 + y + 2, RED, false);
            if (mouseX >= sx && mouseX < sx + font.width(stamp) && mouseY >= y0 + y && mouseY < y0 + y + 11) {
                graphics.setTooltipForNextFrame(say("by", photo.who(), photo.day()), mouseX, mouseY);
            }
        }
        y += 84;
        for (Note note : Note.values()) {
            if (!note.fits(species)) {
                continue;
            }
            JournalNotes.Entry entry = notes.entries().get(note.key(species));
            graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK, x0 + LEFT, y0 + y, entry == null ? 0 : 16, 212, 11, 11, 512, 256);
            graphics.text(font, say("note." + note.id()), x0 + LEFT + 15, y0 + y + 2, entry == null ? FADED : INK, false);
            if (entry != null && mouseX >= x0 + LEFT && mouseX < x0 + LEFT + PAGE && mouseY >= y0 + y && mouseY < y0 + y + 12) {
                graphics.setTooltipForNextFrame(say("by", entry.who(), entry.day()), mouseX, mouseY);
            }
            y += 13;
        }

        y = TOP;
        if (!seen) {
            y = section(graphics, y, say("where"), say("where." + id));
            BlockPos land = JournalNotes.land(species).map(notes.leads()::get).orElse(null);
            if (land != null) {
                y = write(graphics, RIGHT, y, say("land.here", Bearing.distance(minecraft.player.getX(), minecraft.player.getZ(), land), Bearing.way(minecraft.player.getX(), minecraft.player.getZ(), land)), RED) + 5;
            }
        } else {
            y = section(graphics, y, say("about"), say("about." + id));
            if (species != Species.TYRANNOSAURUS || tame) {
                y = section(graphics, y, say("win"), say("win." + id));
            }
            if (tame && Note.RIDDEN.fits(species)) {
                section(graphics, y, say("ride"), say("ride." + id));
            }
        }
        if (species == Species.TYRANNOSAURUS && !tame) {
            lair(graphics, notes, y);
        }
    }

    private void lair(GuiGraphicsExtractor graphics, JournalNotes notes, int y) {
        if (notes.lair().isEmpty()) {
            section(graphics, y, say("lair"), say("lair.unknown", notes.othersSeen(), JournalNotes.KING_NEEDS));
            return;
        }
        var lair = notes.lair().get();
        var player = minecraft.player;
        y = section(graphics, y, say("lair"), say("lair.known", Bearing.distance(0, 0, lair), Bearing.way(0, 0, lair)));
        y = write(graphics, RIGHT, y - 4, say("lair.here", Bearing.distance(player.getX(), player.getZ(), lair), Bearing.way(player.getX(), player.getZ(), lair)), RED) + 5;
        section(graphics, y, say("plan"), say("plan.text"));
    }

    /** Faint until somebody has been there. */
    private void place(GuiGraphicsExtractor graphics, JournalNotes notes, Site place, int x, int mouseX, int mouseY) {
        boolean found = notes.has(place);
        BlockPos lead = notes.leads().get(JournalNotes.key(place));
        int y = title(graphics, x, found || lead != null ? say("place." + place.id()) : say("place.unknown"));
        picture(graphics, place.id(), found ? "painted" : "shape", x + 1, y);
        y += 84;
        if (lead != null) {
            y = write(graphics, x, y, say("lair.here", Bearing.distance(minecraft.player.getX(), minecraft.player.getZ(), lead),
                    Bearing.way(minecraft.player.getX(), minecraft.player.getZ(), lead)), RED) + 2;
        }
        write(graphics, x, y, found ? say("place." + place.id() + ".about") : lead != null ? say("place." + place.id() + ".lead") : say("place.unheard"), found || lead != null ? INK : FADED);
        JournalNotes.Entry entry = notes.entries().get(JournalNotes.key(place));
        if (entry != null && mouseX >= x0 + x && mouseX < x0 + x + PAGE && mouseY >= y0 + TOP && mouseY < y0 + TOP + 97) {
            graphics.setTooltipForNextFrame(say("by", entry.who(), entry.day()), mouseX, mouseY);
        }
    }

    /** How to brush a fossil out, the first find and every skull: drawn once somebody has found it, a blank on the page before. */
    private void fossils(GuiGraphicsExtractor graphics, JournalNotes notes, int mouseX, int mouseY) {
        int y = title(graphics, LEFT, say("fossils"));
        y = write(graphics, LEFT, y, say("fossils.how"), INK) + 4;
        List<String> rows = new java.util.ArrayList<>(List.of("first"));
        rows.addAll(JournalNotes.SKULLS);
        for (String row : rows) {
            JournalNotes.Entry entry = notes.entries().get(JournalNotes.fossilKey(row));
            boolean found = entry != null;
            if (row.equals("first")) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK, x0 + LEFT + 2, y0 + y + 2, found ? 16 : 0, 212, 11, 11, 512, 256);
            } else if (found) {
                graphics.item(new net.minecraft.world.item.ItemStack(com.xdenside.dinosaurs.registry.ModBlocks.SKULLS.get(row).get()), x0 + LEFT, y0 + y);
            } else {
                graphics.fill(x0 + LEFT + 2, y0 + y + 2, x0 + LEFT + 14, y0 + y + 14, 0x33805F3C);
            }
            Component text = row.equals("first") ? say("fossils.first") : found ? Component.translatable("block.dinosaurs." + row + "_skull") : say("fossils.missing");
            graphics.text(font, text, x0 + LEFT + 19, y0 + y + 4, found ? INK : FADED, false);
            if (found && mouseX >= x0 + LEFT && mouseX < x0 + LEFT + PAGE && mouseY >= y0 + y && mouseY < y0 + y + 16) {
                graphics.setTooltipForNextFrame(say("by", entry.who(), entry.day()), mouseX, mouseY);
            }
            y += 17;
        }
    }

    /** The old map in the cover: which way each far land lies from here. */
    private void oldMap(GuiGraphicsExtractor graphics, JournalNotes notes) {
        int y = title(graphics, RIGHT, say("old_map"));
        var player = minecraft.player;
        for (String land : JournalNotes.LANDS) {
            BlockPos at = notes.leads().get(land);
            heading(graphics, RIGHT, y, say(land + ".name"));
            Component way = at == null ? say("old_map.torn") : say("old_map.way", Bearing.distance(player.getX(), player.getZ(), at), Bearing.way(player.getX(), player.getZ(), at));
            y = write(graphics, RIGHT, y + 10, way, at == null ? FADED : INK) + 3;
        }
    }

    // --- pen and paper ----------------------------------------------------------------------------------------------

    private static Component say(String key, Object... with) {
        return Component.translatable("journal.dinosaurs." + key, with);
    }

    private static Component name(DinosaurSpecies species) {
        return Component.translatable("entity.dinosaurs." + species.id());
    }

    private int title(GuiGraphicsExtractor graphics, int x, Component text) {
        graphics.text(font, text, x0 + x + (PAGE - font.width(text)) / 2, y0 + TOP, RED, false);
        graphics.fill(x0 + x + 8, y0 + TOP + 11, x0 + x + PAGE - 8, y0 + TOP + 12, RULE);
        return TOP + 17;
    }

    private void heading(GuiGraphicsExtractor graphics, int x, int y, Component text) {
        graphics.text(font, text, x0 + x, y0 + y, RED, false);
    }

    private int part(GuiGraphicsExtractor graphics, int x, int y, String key) {
        heading(graphics, x, y, say("care." + key));
        return write(graphics, x, y + 10, say("care." + key + ".text"), INK) + 5;
    }

    private int section(GuiGraphicsExtractor graphics, int y, Component heading, Component text) {
        heading(graphics, RIGHT, y, heading);
        return write(graphics, RIGHT, y + 10, text, INK) + 5;
    }

    private int write(GuiGraphicsExtractor graphics, int x, int y, Component text, int colour) {
        for (FormattedCharSequence line : font.split(text, PAGE)) {
            graphics.text(font, line, x0 + x, y0 + y, colour, false);
            y += LINE;
        }
        return y;
    }

    /** Drawn at twice the size it is shown. */
    private void picture(GuiGraphicsExtractor graphics, String animal, String kind, int x, int y) {
        Identifier file = DinosaursMod.id("textures/gui/journal/" + animal + "_" + kind + ".png");
        graphics.blit(file, x0 + x, y0 + y, x0 + x + 128, y0 + y + 80, 0, 1, 0, 1);
    }
}
