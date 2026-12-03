package com.pomberito.client;

import com.pomberito.network.CinematicPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;

/**
 * Estado y logica de las cinematicas del lado cliente:
 *  - bloqueo del jugador (sin movimiento, sin interaccion, mirada fija);
 *  - camara cinematografica: una entidad "camara" que no existe en el mundo se usa como punto de vista;
 *  - barras negras (formato cine) y fundidos a negro.
 *
 * La entidad camara es un Zombie que nunca se agrega al mundo (no se dibuja ni se ejecuta):
 * solo se usa porque su altura de ojos (1.74) es casi igual a la del jugador, y asi la camara
 * no "salta" al activarse ni al devolverla al jugador.
 */
public final class CinematicClient {
    private static final float CAMERA_EYE_HEIGHT = 1.74F;
    private static final int LETTERBOX_TICKS = 10;
    private static final float LETTERBOX_FRACTION = 0.12F;

    private static int clientTicks = 0;

    // bloqueo
    private static boolean locked = false;
    private static float lockYaw = 0.0F;
    private static float lockPitch = 0.0F;

    // camara
    private static boolean cameraActive = false;
    private static Zombie cameraEntity = null;
    private static Vec3 fromPos = Vec3.ZERO;
    private static Vec3 toPos = Vec3.ZERO;
    private static Vec3 lookFrom = Vec3.ZERO;
    private static Vec3 lookTo = Vec3.ZERO;
    private static int shotDuration = 1;
    private static int shotStart = 0;
    private static boolean shotSmooth = false;
    private static int letterbox = 0;

    // fundido
    private static boolean fading = false;
    private static int fadeIn = 0;
    private static int fadeHold = 0;
    private static int fadeOut = 0;
    private static int fadeStart = 0;

    private CinematicClient() {
    }

    // ------------------------------------------------------------------ estado consultado por otras clases

    public static boolean isLocked() {
        return locked;
    }

    public static boolean isCameraActive() {
        return cameraActive;
    }

    /** 0 = sin barras, 1 = barras completas. */
    public static float getLetterboxProgress(float partialTick) {
        float value = letterbox + (cameraActive ? partialTick : -partialTick);
        float t = Mth.clamp(value / LETTERBOX_TICKS, 0.0F, 1.0F);
        return t * t * (3.0F - 2.0F * t);
    }

    public static float getLetterboxFraction() {
        return LETTERBOX_FRACTION;
    }

    /** 0 = pantalla normal, 1 = negro total. */
    public static float getFadeAlpha(float partialTick) {
        if (!fading) {
            return 0.0F;
        }
        float elapsed = (clientTicks - fadeStart) + partialTick;
        if (elapsed < fadeIn) {
            return fadeIn <= 0 ? 1.0F : elapsed / fadeIn;
        }
        elapsed -= fadeIn;
        if (elapsed < fadeHold) {
            return 1.0F;
        }
        elapsed -= fadeHold;
        if (elapsed < fadeOut) {
            return 1.0F - elapsed / fadeOut;
        }
        return 0.0F;
    }

    // ------------------------------------------------------------------ ordenes del servidor

    public static void handle(CinematicPacket packet) {
        switch (packet.type()) {
            case LOCK -> setLocked(true);
            case UNLOCK -> setLocked(false);
            case SHOT -> startShot(packet.values(), packet.ints());
            case CAMERA_END -> endCamera();
            case FADE -> startFade(packet.ints());
        }
    }

    private static void setLocked(boolean value) {
        locked = value;
        if (value) {
            LocalPlayer player = Minecraft.getInstance().player;
            if (player != null) {
                lockYaw = player.getYRot();
                lockPitch = player.getXRot();
            }
        }
    }

    private static void startShot(double[] v, int[] ints) {
        if (v.length < 12 || ints.length < 2) {
            return;
        }
        fromPos = new Vec3(v[0], v[1], v[2]);
        toPos = new Vec3(v[3], v[4], v[5]);
        lookFrom = new Vec3(v[6], v[7], v[8]);
        lookTo = new Vec3(v[9], v[10], v[11]);
        shotDuration = Math.max(1, ints[0]);
        shotSmooth = ints[1] != 0;
        shotStart = clientTicks;
        if (!cameraActive) {
            activateCamera();
        }
    }

    private static void activateCamera() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        if (cameraEntity == null) {
            cameraEntity = new Zombie(minecraft.level);
        }
        cameraActive = true;
        minecraft.setCameraEntity(cameraEntity);
    }

    private static void endCamera() {
        cameraActive = false;
        cameraEntity = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.setCameraEntity(minecraft.player);
        }
    }

    private static void startFade(int[] ints) {
        if (ints.length < 3) {
            return;
        }
        if (ints[0] == 0 && ints[1] == 0 && ints[2] == 0) {
            fading = false;
            return;
        }
        fadeIn = ints[0];
        fadeHold = ints[1];
        fadeOut = ints[2];
        fadeStart = clientTicks;
        fading = true;
    }

    /** Vuelve todo a la normalidad (al desconectarse). */
    public static void reset() {
        locked = false;
        fading = false;
        letterbox = 0;
        if (cameraActive) {
            endCamera();
        }
        cameraActive = false;
        cameraEntity = null;
    }

    // ------------------------------------------------------------------ cada tick y cada cuadro

    public static void tick() {
        clientTicks++;
        letterbox = Mth.clamp(letterbox + (cameraActive ? 1 : -1), 0, LETTERBOX_TICKS);
        if (fading && clientTicks - fadeStart > fadeIn + fadeHold + fadeOut) {
            fading = false;
        }
    }

    /** Se llama al principio de cada cuadro, antes de calcular la camara del mundo. */
    public static void onRenderStart(float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (locked && player != null) {
            player.setYRot(lockYaw);
            player.setXRot(lockPitch);
            player.yRotO = lockYaw;
            player.xRotO = lockPitch;
        }
        if (cameraActive && cameraEntity != null) {
            if (minecraft.getCameraEntity() != cameraEntity) {
                minecraft.setCameraEntity(cameraEntity);
            }
            updateCamera(partialTick);
        }
    }

    private static void updateCamera(float partialTick) {
        float elapsed = (clientTicks - shotStart) + partialTick;
        float t = Mth.clamp(elapsed / shotDuration, 0.0F, 1.0F);
        if (shotSmooth) {
            t = t * t * (3.0F - 2.0F * t);
        }
        Vec3 position = fromPos.lerp(toPos, t);
        Vec3 look = lookFrom.lerp(lookTo, t);

        Vec3 direction = look.subtract(position);
        double horizontal = Math.sqrt(direction.x * direction.x + direction.z * direction.z);
        float yaw = (float) (Mth.atan2(direction.z, direction.x) * (180.0D / Math.PI)) - 90.0F;
        float pitch = (float) -(Mth.atan2(direction.y, horizontal) * (180.0D / Math.PI));

        double y = position.y - CAMERA_EYE_HEIGHT;
        cameraEntity.setPos(position.x, y, position.z);
        cameraEntity.xo = position.x;
        cameraEntity.yo = y;
        cameraEntity.zo = position.z;
        cameraEntity.xOld = position.x;
        cameraEntity.yOld = y;
        cameraEntity.zOld = position.z;
        cameraEntity.setYRot(yaw);
        cameraEntity.yRotO = yaw;
        cameraEntity.setXRot(pitch);
        cameraEntity.xRotO = pitch;
    }
}
