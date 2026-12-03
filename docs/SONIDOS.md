# Sonidos propios

Los sonidos propios del mod se declaran en dos lugares:

1. `src/main/java/com/pomberito/registry/ModSounds.java` (el nombre del sonido).
2. `src/main/resources/assets/pomberito/sounds.json` (qué archivo `.ogg` suena).

## Sonidos actuales

| Sonido | Dónde suena | Estado |
|---|---|---|
| `pomberito:whistle` | el silbido del Pomberito (camino al corral y en el corral) | **provisorio**: usa una flauta de Minecraft hasta que haya un `.ogg` propio |

## Cómo poner tu propio silbido

1. Conseguí el sonido en **`.ogg` (Vorbis) y MONO**. Si lo tenés en mp3/wav o en estéreo, convertilo:
   `ffmpeg -i silbido.mp3 -ac 1 -c:a vorbis -strict -2 whistle.ogg`
   (Los sonidos estéreo no se escuchan "con dirección" ni se apagan con la distancia: tiene que ser mono.)
2. Copialo a `src/main/resources/assets/pomberito/sounds/whistle.ogg`.
3. En `sounds.json`, reemplazá el contenido de `"whistle"` por:

```json
{
  "whistle": {
    "sounds": [ "pomberito:whistle" ]
  }
}
```

Para agregar otro sonido (la risa, los golpes...): sumá una línea en `ModSounds.java` (`register("laugh")`),
una entrada en `sounds.json`, y usá `"pomberito:laugh"` en `Steps.sound(...)` de las escenas.
