package com.pomberito.entity;

import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.dialogue.Speaker;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Set;

/**
 * El Anciano: conoce la verdadera naturaleza del Pomberito. Camina lento.
 */
public class AncianoEntity extends BaseStoryNpc {
    private static final Set<AnimState> STATES = EnumSet.of(
            AnimState.IDLE, AnimState.WALK, AnimState.OBSERVE, AnimState.SIT);

    private static final Set<ActionAnim> ACTIONS = EnumSet.of(
            ActionAnim.POINT, ActionAnim.SCARED);

    public AncianoEntity(EntityType<? extends AncianoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder buildAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.18D);
    }

    @Override
    public String getModelName() {
        return "anciano";
    }

    @Override
    public Speaker getSpeaker() {
        return Speaker.ANCIANO;
    }

    @Override
    protected Set<AnimState> supportedStates() {
        return STATES;
    }

    @Override
    protected Set<ActionAnim> supportedActions() {
        return ACTIONS;
    }
}
