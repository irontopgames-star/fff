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
 * La criatura final del Dia 5: version deformada y gigante del Pomberito.
 */
public class CriaturaDelMonteEntity extends BaseStoryNpc {
    private static final Set<AnimState> STATES = EnumSet.of(
            AnimState.IDLE, AnimState.WALK, AnimState.CHASE);

    private static final Set<ActionAnim> ACTIONS = EnumSet.of(
            ActionAnim.ROAR, ActionAnim.ATTACK, ActionAnim.TRANSFORM);

    public CriaturaDelMonteEntity(EntityType<? extends CriaturaDelMonteEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder buildAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 200.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.ATTACK_DAMAGE, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    @Override
    public String getModelName() {
        return "criatura_del_monte";
    }

    @Override
    public Speaker getSpeaker() {
        return Speaker.DESCONOCIDO;
    }

    @Override
    protected Set<AnimState> supportedStates() {
        return STATES;
    }

    @Override
    protected Set<ActionAnim> supportedActions() {
        return ACTIONS;
    }

    @Override
    protected boolean supportsTalk() {
        return false;
    }
}
