package com.pomberito.scene;

import net.minecraft.world.phys.Vec3;

/**
 * Un punto del mundo que se calcula en el momento en que lo necesita la escena
 * (por ejemplo "18 bloques delante del jugador" o "donde esta Nico").
 */
@FunctionalInterface
public interface Target {
    Vec3 resolve(SceneContext ctx);
}
