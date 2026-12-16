package com.xdenside.dinosaurs.client;

import com.xdenside.dinosaurs.DinosaursMod;
import net.minecraft.client.model.geom.ModelLayerLocation;

public final class ModModelLayers {
    public static final ModelLayerLocation ANKYLOSAURUS = layer("ankylosaurus");
    public static final ModelLayerLocation BRACHIOSAURUS = layer("brachiosaurus");
    public static final ModelLayerLocation GALLIMIMUS = layer("gallimimus");
    public static final ModelLayerLocation PARASAUROLOPHUS = layer("parasaurolophus");
    public static final ModelLayerLocation PTERANODON = layer("pteranodon");
    public static final ModelLayerLocation TRICERATOPS = layer("triceratops");
    public static final ModelLayerLocation TYRANNOSAURUS = layer("tyrannosaurus");
    public static final ModelLayerLocation VELOCIRAPTOR = layer("velociraptor");
    public static final ModelLayerLocation STEGOSAURUS = layer("stegosaurus");
    public static final ModelLayerLocation DIPLODOCUS = layer("diplodocus");
    public static final ModelLayerLocation COMPSOGNATHUS = layer("compsognathus");
    public static final ModelLayerLocation CART = layer("dinosaur_cart");
    public static final ModelLayerLocation SPINOSAURUS = layer("spinosaurus");
    public static final ModelLayerLocation QUETZALCOATLUS = layer("quetzalcoatlus");
    public static final ModelLayerLocation ICHTHYOSAURUS = layer("ichthyosaurus");
    public static final ModelLayerLocation ARCHELON = layer("archelon");
    public static final ModelLayerLocation PLESIOSAURUS = layer("plesiosaurus");
    public static final ModelLayerLocation MOSASAURUS = layer("mosasaurus");
    public static final ModelLayerLocation ALLOSAURUS = layer("allosaurus");
    public static final ModelLayerLocation PACHYRHINOSAURUS = layer("pachyrhinosaurus");
    public static final ModelLayerLocation NANUQSAURUS = layer("nanuqsaurus");
    // the river swamp, the badlands and the canyon
    public static final ModelLayerLocation SARCOSUCHUS = layer("sarcosuchus");
    public static final ModelLayerLocation BARYONYX = layer("baryonyx");
    public static final ModelLayerLocation PROTOCERATOPS = layer("protoceratops");
    public static final ModelLayerLocation OVIRAPTOR = layer("oviraptor");
    public static final ModelLayerLocation DILOPHOSAURUS = layer("dilophosaurus");
    public static final ModelLayerLocation PACHYCEPHALOSAURUS = layer("pachycephalosaurus");
    public static final ModelLayerLocation THERIZINOSAURUS = layer("therizinosaurus");
    public static final ModelLayerLocation TROODON = layer("troodon");
    public static final ModelLayerLocation CARNOTAURUS = layer("carnotaurus");
    public static final ModelLayerLocation IGUANODON = layer("iguanodon");
    public static final ModelLayerLocation MICRORAPTOR = layer("microraptor");
    public static final ModelLayerLocation DEINONYCHUS = layer("deinonychus");
    public static final ModelLayerLocation KENTROSAURUS = layer("kentrosaurus");

    private ModModelLayers() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(DinosaursMod.id(name), "main");
    }
}
