package com.pomberito.story;

import com.pomberito.PomberitoMod;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Progreso de la historia. Se guarda con el mundo (SavedData del Overworld),
 * asi que sobrevive a cerrar y reabrir el mundo.
 *
 * La historia es UNA sola noche dividida en actos (1 a 5): el "dia" de este estado es el numero de acto.
 * Guarda: fase, acto actual, eventos ya ejecutados (nunca se repiten), banderas (flags),
 * la escena en curso, la mision en curso, lugares importantes del mundo (puntos con nombre)
 * y la dificultad que tenia el mundo antes de empezar (para devolverla al terminar).
 */
public class StoryState extends SavedData {
    private static final String DATA_NAME = PomberitoMod.MODID + "_story";

    public static final int FIRST_DAY = 1;
    public static final int LAST_DAY = 5;

    private StoryPhase phase = StoryPhase.NOT_STARTED;
    private int day = 0;
    private final Set<String> doneEvents = new LinkedHashSet<>();
    private final Set<String> flags = new LinkedHashSet<>();
    private String activeScene = null;
    private BlockPos anchor = null;
    private int previousDifficulty = -1;
    private String questId = null;
    private int questIndex = 0;
    private final Map<String, BlockPos> points = new LinkedHashMap<>();

    public StoryState() {
    }

    public static StoryState get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(StoryState::load, StoryState::new, DATA_NAME);
    }

    // ------------------------------------------------------------------ fase y acto

    public StoryPhase getPhase() {
        return phase;
    }

    /** Numero de acto actual (0 si la historia no empezo). */
    public int getDay() {
        return day;
    }

    public boolean isRunning() {
        return phase == StoryPhase.DAY || phase == StoryPhase.NIGHT;
    }

    /** Inicia la historia en el acto 1 (si ya estaba iniciada no hace nada). */
    public boolean start() {
        if (phase != StoryPhase.NOT_STARTED) {
            return false;
        }
        phase = StoryPhase.NIGHT;
        day = FIRST_DAY;
        setDirty();
        return true;
    }

    public void setDay(int newDay) {
        day = Math.max(FIRST_DAY, Math.min(LAST_DAY, newDay));
        if (phase != StoryPhase.ENDED) {
            phase = StoryPhase.NIGHT;
        }
        setDirty();
    }

    public void setPhase(StoryPhase newPhase) {
        phase = newPhase;
        setDirty();
    }

    /** Borra todo el progreso. */
    public void resetAll() {
        phase = StoryPhase.NOT_STARTED;
        day = 0;
        doneEvents.clear();
        flags.clear();
        activeScene = null;
        anchor = null;
        questId = null;
        questIndex = 0;
        points.clear();
        setDirty();
    }

    // ------------------------------------------------------------------ eventos

    public boolean isEventDone(String id) {
        return doneEvents.contains(id);
    }

    public void markEventDone(String id) {
        if (doneEvents.add(id)) {
            setDirty();
        }
    }

    public void unmarkEvent(String id) {
        if (doneEvents.remove(id)) {
            setDirty();
        }
    }

    public Set<String> getDoneEvents() {
        return Collections.unmodifiableSet(doneEvents);
    }

    // ------------------------------------------------------------------ flags

    public boolean hasFlag(String flag) {
        return flags.contains(flag);
    }

    public void setFlag(String flag, boolean value) {
        boolean changed = value ? flags.add(flag) : flags.remove(flag);
        if (changed) {
            setDirty();
        }
    }

    public Set<String> getFlags() {
        return Collections.unmodifiableSet(flags);
    }

    // ------------------------------------------------------------------ escena activa y punto de partida

    /** Escena que se esta ejecutando (o que estaba ejecutandose al cerrar el mundo), o null. */
    public String getActiveScene() {
        return activeScene;
    }

    public void setActiveScene(String sceneId) {
        this.activeScene = sceneId;
        setDirty();
    }

    /** Lugar donde empezo la historia (la casa del jugador), o null. */
    public BlockPos getAnchor() {
        return anchor;
    }

    public void setAnchor(BlockPos pos) {
        this.anchor = pos;
        setDirty();
    }

    // ------------------------------------------------------------------ dificultad previa

    /** Id de la dificultad que tenia el mundo antes de empezar la historia, o -1. */
    public int getPreviousDifficulty() {
        return previousDifficulty;
    }

    public void setPreviousDifficulty(int difficultyId) {
        this.previousDifficulty = difficultyId;
        setDirty();
    }

    // ------------------------------------------------------------------ mision en curso

    public String getQuestId() {
        return questId;
    }

    public int getQuestIndex() {
        return questIndex;
    }

    public void setQuest(String id, int index) {
        this.questId = id;
        this.questIndex = index;
        setDirty();
    }

    public void setQuestIndex(int index) {
        this.questIndex = index;
        setDirty();
    }

    public void clearQuest() {
        this.questId = null;
        this.questIndex = 0;
        setDirty();
    }

    // ------------------------------------------------------------------ puntos con nombre

    /** Un lugar importante del mundo (la puerta de la casa, el corral...), o null. */
    public BlockPos getPoint(String name) {
        return points.get(name);
    }

    public void setPoint(String name, BlockPos pos) {
        points.put(name, pos);
        setDirty();
    }

    public Map<String, BlockPos> getPoints() {
        return Collections.unmodifiableMap(points);
    }

    // ------------------------------------------------------------------ guardado

    public static StoryState load(CompoundTag tag) {
        StoryState state = new StoryState();
        try {
            state.phase = StoryPhase.valueOf(tag.getString("Phase"));
        } catch (IllegalArgumentException ex) {
            state.phase = StoryPhase.NOT_STARTED;
        }
        state.day = tag.getInt("Day");
        readStrings(tag, "DoneEvents", state.doneEvents);
        readStrings(tag, "Flags", state.flags);
        if (tag.contains("ActiveScene")) {
            state.activeScene = tag.getString("ActiveScene");
        }
        if (tag.contains("Anchor")) {
            state.anchor = NbtUtils.readBlockPos(tag.getCompound("Anchor"));
        }
        state.previousDifficulty = tag.contains("PreviousDifficulty") ? tag.getInt("PreviousDifficulty") : -1;
        if (tag.contains("QuestId")) {
            state.questId = tag.getString("QuestId");
        }
        state.questIndex = tag.getInt("QuestIndex");
        CompoundTag pointsTag = tag.getCompound("Points");
        for (String key : pointsTag.getAllKeys()) {
            state.points.put(key, NbtUtils.readBlockPos(pointsTag.getCompound(key)));
        }
        return state;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putString("Phase", phase.name());
        tag.putInt("Day", day);
        writeStrings(tag, "DoneEvents", doneEvents);
        writeStrings(tag, "Flags", flags);
        if (activeScene != null) {
            tag.putString("ActiveScene", activeScene);
        }
        if (anchor != null) {
            tag.put("Anchor", NbtUtils.writeBlockPos(anchor));
        }
        tag.putInt("PreviousDifficulty", previousDifficulty);
        if (questId != null) {
            tag.putString("QuestId", questId);
        }
        tag.putInt("QuestIndex", questIndex);
        CompoundTag pointsTag = new CompoundTag();
        for (Map.Entry<String, BlockPos> entry : points.entrySet()) {
            pointsTag.put(entry.getKey(), NbtUtils.writeBlockPos(entry.getValue()));
        }
        tag.put("Points", pointsTag);
        return tag;
    }

    private static void writeStrings(CompoundTag tag, String key, Set<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        tag.put(key, list);
    }

    private static void readStrings(CompoundTag tag, String key, Set<String> into) {
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            into.add(list.getString(i));
        }
    }
}
