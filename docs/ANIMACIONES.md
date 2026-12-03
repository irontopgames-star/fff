# Contrato de animaciones

Cada personaje necesita un `.animation.json` con **exactamente** estos nombres (`animation.<modelo>.<id>`) y un `.geo.json` con estos huesos: `root`, `body`, `head`, `right_arm`, `left_arm`, `right_leg`, `left_leg` (y `hat` si lleva sombrero).

- **Estado (bucle)**: se activa con `AnimState` (comando `/pomberito anim state <id>`).
- **Acción (una vez)**: se dispara desde un evento (comando `/pomberito anim action <id>`).
- **talk (bucle)**: se activa sola mientras el personaje habla en un diálogo.

Los tres grupos corren en controladores separados: **cada grupo debe mover huesos distintos** (estados: piernas/cuerpo · acciones: brazos/cabeza · talk: cabeza) para que no se pisen.

Si cambiás el largo de una animación de acción en Blockbench, avisame: el servidor usa esa duración para sincronizar las escenas.

## Nico (`nico`)

Archivos: `geo/entity/nico.geo.json`, `animations/entity/nico.animation.json`, `textures/entity/nico.png`

| Nombre de la animación | Tipo | Qué es |
|---|---|---|
| `animation.nico.idle` | estado (bucle) | Quieto |
| `animation.nico.walk` | estado (bucle) | Caminar |
| `animation.nico.run` | estado (bucle) | Correr |
| `animation.nico.crouch` | estado (bucle) | Agacharse |
| `animation.nico.observe` | estado (bucle) | Observar |
| `animation.nico.back_away` | estado (bucle) | Retroceder |
| `animation.nico.tremble` | estado (bucle) | Temblar |
| `animation.nico.sleep` | estado (bucle) | Dormir |
| `animation.nico.surprised` | acción (una vez) | Sorpresa |
| `animation.nico.point` | acción (una vez) | Señalar |
| `animation.nico.scared` | acción (una vez) | Asustarse |
| `animation.nico.scream` | acción (una vez) | Gritar |
| `animation.nico.attack` | acción (una vez) | Atacar |
| `animation.nico.talk` | hablar (bucle) | Hablar |

## Pomberito (`pomberito`)

Archivos: `geo/entity/pomberito.geo.json`, `animations/entity/pomberito.animation.json`, `textures/entity/pomberito.png`

| Nombre de la animación | Tipo | Qué es |
|---|---|---|
| `animation.pomberito.idle` | estado (bucle) | Quieto |
| `animation.pomberito.walk` | estado (bucle) | Caminar |
| `animation.pomberito.run` | estado (bucle) | Correr |
| `animation.pomberito.sit` | estado (bucle) | Sentarse |
| `animation.pomberito.sleep` | estado (bucle) | Dormir |
| `animation.pomberito.cry` | estado (bucle) | Llorar |
| `animation.pomberito.stare` | estado (bucle) | Mirar fijamente |
| `animation.pomberito.hide` | estado (bucle) | Esconderse |
| `animation.pomberito.crawl` | estado (bucle) | Arrastrarse |
| `animation.pomberito.ceiling_walk` | estado (bucle) | Caminar por techos (boca abajo) |
| `animation.pomberito.jump` | acción (una vez) | Saltar |
| `animation.pomberito.eat` | acción (una vez) | Comer |
| `animation.pomberito.laugh` | acción (una vez) | Reír |
| `animation.pomberito.turn_head` | acción (una vez) | Girar la cabeza |
| `animation.pomberito.transform` | acción (una vez) | Transformarse |
| `animation.pomberito.attack` | acción (una vez) | Atacar |

## El Anciano (`anciano`)

Archivos: `geo/entity/anciano.geo.json`, `animations/entity/anciano.animation.json`, `textures/entity/anciano.png`

| Nombre de la animación | Tipo | Qué es |
|---|---|---|
| `animation.anciano.idle` | estado (bucle) | Quieto |
| `animation.anciano.walk` | estado (bucle) | Caminar |
| `animation.anciano.observe` | estado (bucle) | Observar |
| `animation.anciano.sit` | estado (bucle) | Sentarse |
| `animation.anciano.point` | acción (una vez) | Señalar |
| `animation.anciano.scared` | acción (una vez) | Asustarse |
| `animation.anciano.talk` | hablar (bucle) | Hablar |

## Criatura del Monte (final) (`criatura_del_monte`)

Archivos: `geo/entity/criatura_del_monte.geo.json`, `animations/entity/criatura_del_monte.animation.json`, `textures/entity/criatura_del_monte.png`

| Nombre de la animación | Tipo | Qué es |
|---|---|---|
| `animation.criatura_del_monte.idle` | estado (bucle) | Quieto |
| `animation.criatura_del_monte.walk` | estado (bucle) | Caminar |
| `animation.criatura_del_monte.chase` | estado (bucle) | Perseguir |
| `animation.criatura_del_monte.roar` | acción (una vez) | Rugir |
| `animation.criatura_del_monte.attack` | acción (una vez) | Atacar |
| `animation.criatura_del_monte.transform` | acción (una vez) | Transformarse |
