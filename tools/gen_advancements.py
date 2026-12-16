"""Writes the advancement tab and its English lines. Every criterion is awarded from code (Achievements.java)."""
import json, pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = ROOT / "src/main/resources/data/dinosaurs/advancement"
LANG = ROOT / "src/main/resources/assets/dinosaurs/lang/en_us.json"

SPECIES = ["triceratops", "parasaurolophus", "ankylosaurus", "brachiosaurus", "diplodocus", "gallimimus", "stegosaurus",
           "pachyrhinosaurus", "protoceratops", "pachycephalosaurus", "kentrosaurus", "iguanodon", "therizinosaurus", "archelon", "plesiosaurus", "ichthyosaurus",
           "compsognathus", "oviraptor", "microraptor", "troodon", "velociraptor", "dilophosaurus", "pteranodon", "quetzalcoatlus", "baryonyx",
           "carnotaurus", "deinonychus", "allosaurus", "nanuqsaurus", "sarcosuchus", "mosasaurus", "spinosaurus", "tyrannosaurus"]
NEVER_FRIENDS = {"mosasaurus", "sarcosuchus", "carnotaurus"}
SKULLS = ["tyrannosaurus", "triceratops", "spinosaurus", "velociraptor", "mosasaurus"]
LANDS = ["swamp", "badlands", "canyon", "snow", "sea"]

# id, parent, icon, frame, title, description, criteria (None = one "done")
TREE = [
    ("field_notes", None, "dinosaurs:field_journal", "task", "Dinosaurs and More Dinosaurs", "Open the field journal and start writing", None),
    ("first_sighting", "field_notes", "dinosaurs:fossil_tooth", "task", "Something Big in the Ferns", "See your first dinosaur", None),
    ("field_guide", "first_sighting", "minecraft:writable_book", "challenge", "Every Page Filled", "See every kind of animal in the journal", SPECIES),
    ("new_friend", "field_notes", "dinosaurs:giant_leaf", "task", "Earned Their Trust", "Win a dinosaur over with food it likes", None),
    ("saddle_up", "new_friend", "dinosaurs:dinosaur_saddle", "task", "Long Way Down", "Ride a dinosaur", None),
    ("bone_armour", "saddle_up", "dinosaurs:dinosaur_armour", "task", "Bone and Iron", "Put armour on a grown dinosaur", None),
    ("heavy_haul", "saddle_up", "dinosaurs:dinosaur_cart", "task", "Heavy Haul", "Hitch a cart to a horned dinosaur", None),
    ("hatchling", "new_friend", "dinosaurs:triceratops_egg", "task", "Little Feet", "Be there when an egg hatches", None),
    ("rare_coat", "hatchling", "dinosaurs:insect_amber", "goal", "One in a Hundred", "Hatch a golden, ghost or coal coat", None),
    ("whole_menagerie", "new_friend", "dinosaurs:nest_bed", "challenge", "Friends with Everyone", "Befriend every kind that can be befriended",
     [s for s in SPECIES if s not in NEVER_FRIENDS]),
    ("first_fossil", "field_notes", "dinosaurs:bone_brush", "task", "Brushed Clean", "Brush a fossil out of the rock", None),
    ("skull_collector", "first_fossil", "dinosaurs:tyrannosaurus_skull", "goal", "Five Skulls", "Find every kind of fossil skull", SKULLS),
    ("far_lands", "field_notes", "minecraft:compass", "goal", "Far and Wide", "Walk in the swamp, the badlands, the canyons, the snow and the open sea", LANDS),
    ("eagle_eye", "far_lands", "minecraft:spyglass", "task", "Bird's-Eye View", "Spot a far-off place from high ground or from the air", None),
    ("the_titan", "eagle_eye", "dinosaurs:ancient_bone", "goal", "Bones of a Giant", "Walk through the Titan", None),
    ("say_cheese", "first_sighting", "dinosaurs:field_camera", "task", "Hold Still", "Photograph a dinosaur", None),
    ("photo_album", "say_cheese", "dinosaurs:photograph", "goal", "The Photo Album", "Photograph ten different kinds", None),
    ("alpha_slayer", "field_notes", "dinosaurs:alpha_tooth", "challenge", "Top of the Food Chain", "Bring down an alpha, alone or together", None),
    ("hidden_valley", "eagle_eye", "dinosaurs:magnolia_leaves", "goal", "The Hidden Valley", "Find the green valley inside the ring of cliffs", None),
]


GONE = ["dig_site", "old_camp"]      # nobody else was ever here


def write():
    lang = json.loads(LANG.read_text())
    for adv in GONE:
        (OUT / f"{adv}.json").unlink(missing_ok=True)
        lang.pop(f"advancement.dinosaurs.{adv}", None)
        lang.pop(f"advancement.dinosaurs.{adv}.desc", None)
    for adv, parent, icon, frame, title, desc, crits in TREE:
        names = crits or ["done"]
        data = {}
        if parent:
            data["parent"] = f"dinosaurs:{parent}"
        display = {"icon": {"id": icon}, "title": {"translate": f"advancement.dinosaurs.{adv}"},
                   "description": {"translate": f"advancement.dinosaurs.{adv}.desc"}, "frame": frame,
                   "show_toast": True, "announce_to_chat": True}
        if not parent:
            display["background"] = "dinosaurs:block/banded_limestone"
            display["show_toast"] = False
            display["announce_to_chat"] = False
        data["display"] = display
        data["criteria"] = {n: {"trigger": "minecraft:impossible"} for n in names}
        data["requirements"] = [[n] for n in names]
        (OUT / f"{adv}.json").write_text(json.dumps(data, indent=2) + "\n")
        lang[f"advancement.dinosaurs.{adv}"] = title
        lang[f"advancement.dinosaurs.{adv}.desc"] = desc
    LANG.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    write()
