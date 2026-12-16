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
    public static final ModelLayerLocation PLESIOSAURUS = layer("plesiosaurus");
    public static final ModelLayerLocation MOSASAURUS = layer("mosasaurus");
    public static final ModelLayerLocation ALLOSAURUS = layer("allosaurus");
    public static final ModelLayerLocation PACHYRHINOSAURUS = layer("pachyrhinosaurus");
    public static final ModelLayerLocation NANUQSAURUS = layer("nanuqsaurus");

    private ModModelLayers() {}

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(DinosaursMod.id(name), "main");
    }
}
