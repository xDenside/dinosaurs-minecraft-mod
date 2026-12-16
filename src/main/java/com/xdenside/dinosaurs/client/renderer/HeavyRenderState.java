package com.xdenside.dinosaurs.client.renderer;

import com.xdenside.dinosaurs.entity.dinosaur.HeavyDinosaurEntity.Action;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;

public class HeavyRenderState extends LivingEntityRenderState {
    /** Full strides walked so far. */
    public float gait;
    /** 0 standing, 1 walking. */
    public float stride;
    /** 0 walking, 1 running. */
    public float run;
    /** Degrees per tick the body is turning. */
    public float turn;
    public float ridden;
    public float stalk;
    public float charge;
    /** 1 for a hatchling, 0 for an adult: how childlike the proportions are. */
    public float baby;
    public boolean saddled;
    /** Colour of the saddle blanket, or -1. */
    public int cloth = -1;
    /** Carried in its mouth. */
    public final ItemStackRenderState carried = new ItemStackRenderState();
    public Action action = Action.NONE;
    /** Ticks since the action started. */
    public float actionTime;
    /** ARGB tint of its coat; white for the usual colour. */
    public int coat = -1;
    public boolean armoured;
    /** A rare wild alpha: darker, scarred. */
    public boolean alpha;
    public boolean bags;
    /** Blocks (at adult size) the body is lowered while it lies down to rest; see client/alive/RestPose. */
    public float rest;
}
