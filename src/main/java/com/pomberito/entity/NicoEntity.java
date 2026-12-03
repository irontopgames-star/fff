package com.pomberito.entity;

import com.pomberito.ai.NicoBrain;
import com.pomberito.ai.NicoState;
import com.pomberito.ai.goal.ExploreGoal;
import com.pomberito.ai.goal.FleeGoal;
import com.pomberito.ai.goal.FollowLeaderGoal;
import com.pomberito.ai.goal.InvestigateGoal;
import com.pomberito.ai.goal.ProtectPlayerGoal;
import com.pomberito.ai.goal.StoryLookAtPlayerGoal;
import com.pomberito.anim.ActionAnim;
import com.pomberito.anim.AnimState;
import com.pomberito.dialogue.Speaker;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.OpenDoorGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.Set;

/**
 * Nico: el companero del jugador y principal narrador de la historia.
 *
 * Tiene IA propia (ver {@link NicoBrain} y los objetivos en com.pomberito.ai.goal):
 * sigue al jugador, usa puertas, investiga, se asusta, huye y protege al jugador.
 */
public class NicoEntity extends BaseStoryNpc {
    private static final Set<AnimState> STATES = EnumSet.of(
            AnimState.IDLE, AnimState.WALK, AnimState.RUN, AnimState.CROUCH, AnimState.OBSERVE,
            AnimState.BACK_AWAY, AnimState.TREMBLE, AnimState.SLEEP);

    private static final Set<ActionAnim> ACTIONS = EnumSet.of(
            ActionAnim.SURPRISED, ActionAnim.POINT, ActionAnim.SCARED, ActionAnim.SCREAM, ActionAnim.ATTACK);

    private NicoState behavior = NicoState.NORMAL;
    private BlockPos investigateTarget;
    private boolean observing;
    private Entity threat;
    private int calmTicks;

    public NicoEntity(EntityType<? extends NicoEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder buildAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.FOLLOW_RANGE, 48.0D);
    }

    // ------------------------------------------------------------------ IA

    @Override
    protected void registerGoals() {
        super.registerGoals();
        this.goalSelector.addGoal(1, new OpenDoorGoal(this, true));
        this.goalSelector.addGoal(2, new FleeGoal(this,
                () -> this.getBehavior() == NicoState.FLEEING, this::getThreat, 1.35D, 24.0D));
        this.goalSelector.addGoal(3, new ProtectPlayerGoal(this));
        this.goalSelector.addGoal(4, new InvestigateGoal(this));
        this.goalSelector.addGoal(5, new FollowLeaderGoal(this,
                this::followsPlayer, this::getNearestPlayer, 5.0D, 3.0D, 1.0D, 1.35D));
        this.goalSelector.addGoal(6, new ExploreGoal(this));
        this.goalSelector.addGoal(7, new StoryLookAtPlayerGoal(this, 8.0F));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        NicoBrain.tick(this);
    }

    private boolean followsPlayer() {
        if (behavior == NicoState.NORMAL) {
            return true;
        }
        if (behavior == NicoState.EXPLORING) {
            Player player = getNearestPlayer();
            return player != null && distanceToSqr(player) > 14.0D * 14.0D;
        }
        return false;
    }

    public NicoState getBehavior() {
        return behavior;
    }

    public void setBehavior(NicoState state) {
        if (this.behavior == state) {
            return;
        }
        this.behavior = state;
        if (state != NicoState.INVESTIGATING) {
            this.investigateTarget = null;
            this.observing = false;
        }
        this.getNavigation().stop();
    }

    /** Nico va hasta ese punto, lo observa un rato y despues vuelve a acompanar al jugador. */
    public void investigate(BlockPos target) {
        this.investigateTarget = target;
        this.observing = false;
        setBehavior(NicoState.INVESTIGATING);
    }

    public BlockPos getInvestigateTarget() {
        return investigateTarget;
    }

    public void finishInvestigating() {
        this.investigateTarget = null;
        this.observing = false;
        setBehavior(NicoState.NORMAL);
    }

    public boolean isObserving() {
        return observing;
    }

    public void setObserving(boolean value) {
        this.observing = value;
    }

    public Entity getThreat() {
        if (threat != null && (threat.isRemoved() || !threat.isAlive())) {
            threat = null;
        }
        return threat;
    }

    public void setThreat(Entity value) {
        this.threat = value;
    }

    public void resetCalm() {
        this.calmTicks = 0;
    }

    public int addCalm(int ticks) {
        this.calmTicks += ticks;
        return this.calmTicks;
    }

    // ------------------------------------------------------------------ guardado

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        NicoState saved = behavior == NicoState.CINEMATIC ? NicoState.NORMAL : behavior;
        tag.putString("NicoBehavior", saved.getId());
        if (investigateTarget != null) {
            tag.put("InvestigateTarget", NbtUtils.writeBlockPos(investigateTarget));
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        NicoState.byId(tag.getString("NicoBehavior"))
                .filter(state -> state != NicoState.CINEMATIC)
                .ifPresent(state -> this.behavior = state);
        if (tag.contains("InvestigateTarget")) {
            this.investigateTarget = NbtUtils.readBlockPos(tag.getCompound("InvestigateTarget"));
        }
    }

    // ------------------------------------------------------------------ personaje

    @Override
    public String getModelName() {
        return "nico";
    }

    @Override
    public Speaker getSpeaker() {
        return Speaker.NICO;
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
