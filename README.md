# Pomberito — El Horror del Monte

Mod de terror narrativo para **Minecraft Java 1.20.1** (Forge 47.x, Java 17, GeckoLib 4.x).
Cinco días de historia, un NPC compañero (Nico) que narra con diálogos automáticos, el Pomberito,
el Anciano y una criatura final.

## Cómo obtener el mod (.jar) desde GitHub

1. Creá un repositorio nuevo en GitHub (vacío).
2. Subí **todo el contenido de esta carpeta** (incluida la carpeta oculta `.github`).
   - Lo más seguro: GitHub Desktop o `git add . && git commit && git push`.
   - Si usás la web y no aparece `.github/workflows/build.yml` en el repo, creá ese archivo a mano
     (*Add file → Create new file*, nombre `.github/workflows/build.yml`) y pegá su contenido.
3. Entrá a la pestaña **Actions**. Se ejecuta solo "Compilar mod" (la primera vez tarda ~10 minutos
   porque descarga Minecraft y las herramientas de Forge).
4. Cuando termina en verde, abrí esa ejecución y bajá **pomberito-mod** (Artifacts): adentro está el `.jar`.
   - Si queda en rojo: copiame el error del log y lo corrijo.
5. Opcional: si subís un tag que empiece con `v` (por ejemplo `v0.1.0`) el `.jar` también se publica en *Releases*.

## Cómo instalarlo

Necesitás en la carpeta `mods` de Minecraft 1.20.1 con **Forge 47.x**:

- `pomberito-0.1.0.jar` (el de arriba)
- **GeckoLib 4.4.x para Forge 1.20.1** (descargalo de CurseForge o Modrinth; es obligatorio)

## Cómo probarlo (en un mundo con cheats activados)

| Comando | Qué hace |
|---|---|
| `/pomberito spawn nico` (o `pomberito`, `anciano`, `criatura`) | Crea el personaje a tu lado |
| `/pomberito dialogue demo` | Diálogos automáticos de Nico (abajo en pantalla) con animación de hablar |
| `/pomberito dialogue say nico d1.nico_01 3` | Una línea suelta (personaje, clave, segundos) |
| `/pomberito anim state <id>` | Pone un estado de bucle a los personajes cercanos (walk, sleep, cry...) |
| `/pomberito anim action <id>` | Dispara una animación de una vez (point, scared, laugh...) |
| `/pomberito story start` | Empieza **La noche del Pomberito**: mundo en dificultad Pacífica, noche congelada y Nico golpea la puerta de tu casa |
| `/pomberito story restart` | Borra todo y vuelve a empezar la noche (también borra los personajes cercanos) |
| `/pomberito story reset` | Borra el progreso y **devuelve** al mundo su dificultad y su ciclo de día y noche |
| `/pomberito story status` / `act <1-5>` | Muestra el estado (acto, misión, puntos, banderas) / salta de acto |
| `/pomberito event list` / `run <id>` / `reset <id>` | Acontecimientos: se ejecutan una sola vez, aunque recargues el mundo |
| `/pomberito ai status` | Muestra el comportamiento y la animación de los personajes cercanos |
| `/pomberito ai nico set <estado>` | `normal`, `exploring`, `scared`, `fleeing`, `protecting` |
| `/pomberito ai nico investigate <x y z>` | Nico va a ese punto, lo observa un rato y vuelve al jugador |
| `/pomberito ai pomberito set <estado>` | `calm`, `playful`, `scared`, `observing`, `hidden`, `aggressive`, `supernatural` (queda bloqueado) |
| `/pomberito ai pomberito auto` | El Pomberito vuelve a elegir su estado según el día y la hora |
| `/pomberito ai cinematic true/false` | Apaga/enciende la IA normal de los personajes cercanos (la usan las escenas) |
| `/pomberito scene list` | Lista las escenas disponibles |
| `/pomberito scene play test_camera` | Prueba la cámara de cine: pantalla a negro, dos planos de cámara, un diálogo y vuelta al juego |
| `/pomberito scene play night_door` / `night_guide` / `night_corral` | Reproduce una escena de la noche suelta (para probar) |
| `/pomberito scene stop` | Cancela la escena en curso y deja todo normal |

Probá persistencia: `/pomberito story start`, `/pomberito event run debug_demo`, salí del mundo y volvé a entrar:
`/pomberito story status` sigue mostrando el acto y el evento como hecho, y el evento no se repite.

## Estado real del proyecto

| Etapa | Estado |
|---|---|
| 0. Proyecto, GeckoLib, compilación en GitHub | Escrito, **sin compilar todavía** (ver abajo) |
| 1. Núcleo: progreso guardado, diálogos automáticos + HUD, acontecimientos, comandos | Implementado, **sin probar en el juego** |
| 2. Entidades y animaciones (4 personajes, 3 controladores GeckoLib) | Implementado con **modelos y animaciones provisorios** |
| 3. IA de Nico y Pomberito | Implementada, **sin probar en el juego** (ver abajo) |
| 4. Motor de escenas y cinemáticas | Implementado, **sin probar en el juego** (ver abajo) |
| 5. Misiones (cartel en pantalla, objetivos, guardado) | Implementado, **sin probar en el juego** |
| 6. La noche, actos 1 y 2 (puerta, leyenda, corral, aparición) | Implementado, **sin probar en el juego** |
| 7. Sistema de terror (sonidos, luces, sustos) | Pendiente |
| 8–10. Actos 3 a 5 (aldea muerta, el Pomberito comiendo, el viejo, ritual, pelea final y amanecer) | Pendiente |
| 11. Pruebas de persistencia y servidor dedicado | Pendiente |

### La noche del Pomberito (historia actual)

La historia dura **una sola noche** y se juega en **dificultad Pacífica** (el comando la activa solo y la devuelve al
terminar con `story reset`), para que no aparezcan otros monstruos. La noche queda congelada hasta el final.
El Pomberito hace daño con un tipo de daño que la dificultad Pacífica **no** anula, así que sigue siendo peligroso.

**Acto 1 – La puerta.** Nico aparece afuera de la puerta más cercana a tu casa y golpea tres veces. Cuando te
acercás, te cuenta (con subtítulos y animaciones de hablar) la leyenda del Pombero y por qué esta noche es distinta.
Empieza la misión *El rastro del Pomberito*.

**Acto 2 – El rastro.** Nico te guía hasta un corral abandonado a ~90 bloques (te espera si te quedás atrás). En el
camino: un silbido a tus espaldas y una sombra entre los árboles. En el corral, animales muertos tumbados en el suelo
(con el modelo real del animal, tinte rojo y charcos de sangre; no sueltan nada), huesos y paja; investigás, las antorchas se apagan de golpe, el Pomberito aparece sobre la cerca (la cámara te obliga a
mirarlo) y se ríe como un hombre grande. Nico propone buscar al viejo de la aldea.

**Actos 3 a 5 (próxima versión):** la aldea muerta, ver al Pomberito comiéndose a un aldeano, el viejo que sabe cómo
debilitarlo, la preparación del ritual y la pelea final hasta el amanecer.

**Cómo probarlo:** `/pomberito story start` (o `story restart` si ya habías empezado). Salí de tu casa por la puerta
cuando oigas los golpes. Si no hay ninguna puerta a 24 bloques, Nico golpea unos pasos delante tuyo.
Si cerrás el mundo a mitad de una escena, al volver a entrar se reinicia sola.

### Cómo funciona el motor de escenas (etapa 4)

Una **escena** (`scene/`) es una lista de **pasos** que el servidor ejecuta en orden: esperar, hablar, caminar,
mirar, animar, hacer aparecer personajes, sonidos, cambiar la hora, y de cine: bloquear al jugador, cámara, fundidos.
Cada paso termina por condición (llegó, terminó el diálogo, terminó la animación), así todo queda sincronizado.
Los pasos se combinan con `parallel` (a la vez) y `sequence` (uno tras otro). El catálogo está en `scene/Steps.java`
y las escenas del juego en `scene/Day1Scenes.java`.

- **Seguridades:** si un paso falla o la escena se pasa de tiempo, se cancela y se devuelve todo a la normalidad
  (el jugador nunca queda trabado). Mientras está bloqueado, el jugador es invulnerable.
- **Cámara:** el cliente usa una "entidad cámara" que no existe en el mundo; las barras negras y el ocultamiento del
  HUD aparecen solos mientras hay cámara de cine. Cada plano mueve la cámara de un punto a otro mientras mira de un
  punto a otro, con movimiento suave opcional.
- **Duración de animaciones:** el servidor sabe cuánto dura cada animación de acción por `ActionAnim.java`. Si cambiás
  el largo de una animación en Blockbench, corré `python3 tools/check_animations.py`: te avisa si no coincide.

### Qué hace la IA (etapa 3)

- **Nico** (`NORMAL`, `EXPLORING`, `INVESTIGATING`, `SCARED`, `FLEEING`, `PROTECTING`, `CINEMATIC`):
  sigue al jugador (camina o corre según la distancia), abre puertas, investiga puntos, se asusta y huye del
  Pomberito agresivo/sobrenatural (desde el Día 4) y de la criatura final, y protege al jugador de monstruos
  comunes golpeándolos. Elige solo la animación que corresponde (correr, temblar, observar).
- **Pomberito** (`CALM`, `PLAYFUL`, `SCARED`, `OBSERVING`, `HIDDEN`, `AGGRESSIVE`, `SUPERNATURAL`): durante la
  historia es siempre sobrenatural, y agresivo en el acto 5 cuando se activa la bandera `d5_chase`
  (fuera de la historia, si lo creás con un comando de prueba, es tranquilo). En estado *sobrenatural* aparece detrás o al costado del jugador, nunca a la
  vista, lo mira fijamente y desaparece si lo miran de frente mucho rato o se acerca.
- **Modo cinematográfico**: cuando una escena controle a un personaje, se apaga toda su IA normal y se vuelve
  invulnerable. Hoy se prueba a mano con `/pomberito ai cinematic`.

**Importante:** este proyecto se escribió sin poder compilarlo (el entorno donde se armó no tiene internet para
bajar Forge ni GeckoLib). Se verificó que la sintaxis y las referencias internas son coherentes, pero
la primera compilación real la hace GitHub. Si falla, el log dice exactamente dónde.

## Sonidos propios

El silbido del Pomberito es **provisorio** (una flauta de Minecraft). Para poner el tuyo: ver [`docs/SONIDOS.md`](docs/SONIDOS.md).

## Recursos que tenés que producir (Blockbench / audio)

Los archivos actuales son **provisorios** (cajas simples con movimientos básicos) para poder probar todo el sistema.
Reemplazalos conservando los mismos nombres de huesos y de animaciones: ver [`docs/ANIMACIONES.md`](docs/ANIMACIONES.md).

- 4 modelos + texturas: Nico, Pomberito (con sombrero de paja), Anciano, criatura final.
- Animaciones de cada uno (lista exacta en `docs/ANIMACIONES.md`), exportadas con el plugin *GeckoLib Animation Utils*.
- Sonidos `.ogg` (etapa 7): llanto, risa de adulto, silbidos, golpes en puerta, pasos, respiración, rugido,
  ambientes y "voz de Nico" pidiendo ayuda. Los que quieras escuchar con dirección tienen que ser **mono**.

`tools/generate_placeholders.py` regenera los provisorios si borrás alguno.

## Estructura

```
src/main/java/com/pomberito/
  anim/       estados y acciones de animación
  dialogue/   diálogos automáticos (cola por jugador, hablante, duración)
  story/      progreso guardado, reglas de la noche, acontecimientos y su programador
  quest/      misiones y objetivos (cartel en pantalla)
  scene/      motor de escenas y las escenas de la noche
  entity/     BaseStoryNpc (GeckoLib) + Nico, Pomberito, Anciano, Criatura
  network/    paquetes servidor -> cliente
  client/     HUD de diálogos y renderizadores
  command/    comandos /pomberito
  registry/   registros de entidades y atributos
```
