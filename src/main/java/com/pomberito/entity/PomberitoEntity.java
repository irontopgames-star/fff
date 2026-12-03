package com.pomberito.entity;

import com.pomberito.ai.PomberitoBrain;
import com.pomberito.ai.PomberitoState;
import com.pomberito.ai.goal.FleeGoal;
import com.pomberito.ai.goal.FollowLeaderGoal;
import com.pomberito.ai.goal.HideGoal;
import com.pomberito.ai.goal.PlayfulGoal;
import com.pomberito.ai.goal.StoryLookAtPlayerGoal;
import com.pomberito.ai.goal.SupernaturalGoal;
import com.pomberito.ai.goal.WatchPlayerGoal;
import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.dialogue.Speaker;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * El Pomberito: criatura pequena con sombrero de paja, inspirada en el Pombero guarani.
 * No habla con subtitulos: se comunica con llanto, risa y silbidos.
 *
 * Su comportamiento ({@link PomberitoState}) lo decide {@link PomberitoBrain} segun el dia,
 * la hora y las banderas de la historia, salvo que una escena lo bloquee en un estado.
 */
public class PomberitoEntity extends BaseStoryNpc {
    private static final Set<AnimState> STATES = EnumSet.of(
            AnimState.IDLE, AnimState.WALK, AnimState.RUN, AnimState.SIT, AnimState.SLEEP,
            AnimState.CRY, AnimState.STARE, AnimState.HIDE, AnimState.CRAWL, AnimState.CEILING_WALK);

    private static final Set<ActionAnim> ACTIONS = EnumSet.of(
            ActionAnim.JUMP, ActionAnim.EAT, ActionAnim.LAUGH, ActionAnim.TURN_HEAD,
            ActionAnim.TRANSFORM, ActionAnim.ATTACK);

    private PomberitoState behavior = PomberitoState.CALM;
    private boolean behaviorLocked = false;
    private LivingEntity leader;
    private int leaderCheckedAt = -1000;

    public PomberitoEntity(EntityType<? extends PomberitoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder buildAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.26D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D)
                .add(Attributes.FOLLOW_RANGE, 32.0D);
    }

    // ------------------------------------------------------------------ IA

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new FleeGoal(this,
                () -> PomberitoEntity.this.getBehavior() == PomberitoState.SCARED,
                PomberitoEntity.this::getNearestPlayer, 1.3D, 14.0D));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25D, false) {
            @Override
            public boolean canUse() {
                return PomberitoEntity.this.isChasing() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return PomberitoEntity.this.isChasing() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(4, new HideGoal(this));
        this.goalSelector.addGoal(5, new SupernaturalGoal(this));
        this.goalSelector.addGoal(6, new WatchPlayerGoal(this,
                () -> PomberitoEntity.this.getBehavior() == PomberitoState.OBSERVING));
        this.goalSelector.addGoal(7, new PlayfulGoal(this));
        this.goalSelector.addGoal(8, new FollowLeaderGoal(this,
                PomberitoEntity.this::followsLeader, PomberitoEntity.this::findLeader, 4.0D, 2.5D, 0.95D, 1.25D));
        this.goalSelector.addGoal(9, new StoryLookAtPlayerGoal(this, 8.0F));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<Player>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return PomberitoEntity.this.isChasing() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return PomberitoEntity.this.isChasing() && super.canContinueToUse();
            }
        });
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        PomberitoBrain.tick(this);
    }

    /**
     * El ataque usa dano "magico" y no el dano normal de mobs: asi la dificultad PACIFICA
     * (que la historia activa para que no aparezcan otros monstruos) no lo reduce a cero.
     */
    @Override
    public boolean doHurtTarget(Entity target) {
        this.playAction(ActionAnim.ATTACK);
        float damage = (float) this.getAttributeValue(Attributes.ATTACK_DAMAGE);
        return target.hurt(this.damageSources().magic(), damage);
    }

    private boolean isChasing() {
        return !isCinematic() && behavior == PomberitoState.AGGRESSIVE;
    }

    private boolean followsLeader() {
        return behavior == PomberitoState.CALM || behavior == PomberitoState.PLAYFUL;
    }

    /** A quien sigue: a Nico si esta cerca, y si no al jugador. Se actualiza cada segundo. */
    public LivingEntity findLeader() {
        if (leader == null || !leader.isAlive() || this.tickCount - leaderCheckedAt >= 20) {
            leaderCheckedAt = this.tickCount;
            List<NicoEntity> nicos = this.level().getEntitiesOfClass(NicoEntity.class, this.getBoundingBox().inflate(32.0D));
            if (!nicos.isEmpty()) {
                leader = nicos.get(0);
            } else {
                leader = getNearestPlayer();
            }
        }
        return leader;
    }

    public PomberitoState getBehavior() {
        return behavior;
    }

    public void setBehavior(PomberitoState state) {
        if (this.behavior == state) {
            return;
        }
        this.behavior = state;
        if (state != PomberitoState.AGGRESSIVE) {
            this.setTarget(null);
        }
        this.getNavigation().stop();
    }

    /** Si es true, el cerebro no cambia el estado solo (lo usan las escenas y los comandos). */
    public boolean isBehaviorLocked() {
        return behaviorLocked;
    }

    public void setBehaviorLocked(boolean locked) {
        this.behaviorLocked = locked;
    }

    // ------------------------------------------------------------------ guardado

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("PomberitoBehavior", behavior.getId());
        tag.putBoolean("PomberitoBehaviorLocked", behaviorLocked);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        PomberitoState.byId(tag.getString("PomberitoBehavior")).ifPresent(state -> this.behavior = state);
        this.behaviorLocked = tag.getBoolean("PomberitoBehaviorLocked");
    }

    // ------------------------------------------------------------------ personaje

    @Override
    public String getModelName() {
        return "pomberito";
    }

    @Override
    public Speaker getSpeaker() {
        return Speaker.POMBERITO;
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
