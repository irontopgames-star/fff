#!/usr/bin/env python3
"""
Genera los recursos PROVISORIOS del mod (modelos, animaciones, texturas, idiomas y documentos).

Sirve para que el mod funcione y se pueda probar TODO el sistema desde el primer dia.
Los modelos y animaciones de verdad se hacen en Blockbench: reemplaza los archivos generados
conservando los MISMOS nombres de hueso y de animacion (ver docs/ANIMACIONES.md).

Uso:   python3 tools/generate_placeholders.py          (modelos, animaciones, texturas, idiomas y documentos)
       python3 tools/generate_placeholders.py --lang   (SOLO idiomas y documentos: no toca tus modelos de Blockbench)
"""
import json
import os
import struct
import sys
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "pomberito")
DOCS = os.path.join(ROOT, "docs")

# ---------------------------------------------------------------------------------------------
# Contrato: que animaciones tiene cada personaje (debe coincidir con las clases *Entity.java)
# ---------------------------------------------------------------------------------------------
ENTITIES = {
    "nico": {
        "label": "Nico",
        "states": ["idle", "walk", "run", "crouch", "observe", "back_away", "tremble", "sleep"],
        "actions": ["surprised", "point", "scared", "scream", "attack"],
        "talk": True,
        "scale": 1.0,
        "base": (60, 110, 190),
        "skin": (225, 180, 140),
        "hat": None,
        "long_arms": False,
        "walk": (1.0, 35, 30, 0),
        "run": (0.6, 55, 50, 8),
    },
    "pomberito": {
        "label": "Pomberito",
        "states": ["idle", "walk", "run", "sit", "sleep", "cry", "stare", "hide", "crawl", "ceiling_walk"],
        "actions": ["jump", "eat", "laugh", "turn_head", "transform", "attack"],
        "talk": False,
        "scale": 0.55,
        "base": (110, 75, 45),
        "skin": (200, 150, 110),
        "hat": "straw",
        "long_arms": False,
        "walk": (0.9, 35, 30, 0),
        "run": (0.55, 55, 50, 8),
    },
    "anciano": {
        "label": "El Anciano",
        "states": ["idle", "walk", "observe", "sit"],
        "actions": ["point", "scared"],
        "talk": True,
        "scale": 1.0,
        "base": (110, 110, 115),
        "skin": (210, 175, 150),
        "hat": None,
        "long_arms": False,
        "walk": (1.8, 18, 10, 8),
        "run": (1.0, 25, 15, 8),
    },
    "criatura_del_monte": {
        "label": "Criatura del Monte (final)",
        "states": ["idle", "walk", "chase"],
        "actions": ["roar", "attack", "transform"],
        "talk": False,
        "scale": 2.8,
        "base": (25, 18, 20),
        "skin": (45, 30, 30),
        "hat": "low",
        "long_arms": True,
        "walk": (2.4, 25, 15, 5),
        "run": (0.9, 40, 50, 15),
    },
}

STATE_DESC = {
    "idle": "Quieto", "walk": "Caminar", "run": "Correr", "sit": "Sentarse", "sleep": "Dormir",
    "cry": "Llorar", "stare": "Mirar fijamente", "hide": "Esconderse", "crawl": "Arrastrarse",
    "ceiling_walk": "Caminar por techos (boca abajo)", "crouch": "Agacharse", "observe": "Observar",
    "back_away": "Retroceder", "tremble": "Temblar", "chase": "Perseguir",
}
ACTION_DESC = {
    "surprised": "Sorpresa", "point": "Señalar", "scared": "Asustarse", "scream": "Gritar",
    "attack": "Atacar", "jump": "Saltar", "eat": "Comer", "laugh": "Reír",
    "turn_head": "Girar la cabeza", "transform": "Transformarse", "roar": "Rugir",
}


# ---------------------------------------------------------------------------------------------
# Modelo geo.json (humanoide de cajas, estilo Minecraft)
# ---------------------------------------------------------------------------------------------
def r3(v):
    return round(v, 3)


def sc(vals, k):
    return [r3(x * k) for x in vals]


def build_geo(name, cfg):
    k = cfg["scale"]
    arm_len = 26 if cfg["long_arms"] else 12
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "body", "parent": "root", "pivot": sc([0, 12, 0], k),
         "cubes": [{"origin": sc([-4, 12, -2], k), "size": sc([8, 12, 4], k), "uv": [16, 16]}]},
        {"name": "head", "parent": "body", "pivot": sc([0, 24, 0], k),
         "cubes": [{"origin": sc([-4, 24, -4], k), "size": sc([8, 8, 8], k), "uv": [0, 0]}]},
        {"name": "right_arm", "parent": "body", "pivot": sc([-5, 22, 0], k),
         "cubes": [{"origin": sc([-8, 24 - arm_len, -2], k), "size": sc([4, arm_len, 4], k), "uv": [40, 16]}]},
        {"name": "left_arm", "parent": "body", "pivot": sc([5, 22, 0], k),
         "cubes": [{"origin": sc([4, 24 - arm_len, -2], k), "size": sc([4, arm_len, 4], k), "uv": [32, 48]}]},
        {"name": "right_leg", "parent": "root", "pivot": sc([-1.9, 12, 0], k),
         "cubes": [{"origin": sc([-3.9, 0, -2], k), "size": sc([4, 12, 4], k), "uv": [0, 16]}]},
        {"name": "left_leg", "parent": "root", "pivot": sc([1.9, 12, 0], k),
         "cubes": [{"origin": sc([-0.1, 0, -2], k), "size": sc([4, 12, 4], k), "uv": [16, 48]}]},
    ]
    if cfg["hat"] == "straw":
        bones.append({"name": "hat", "parent": "head", "pivot": sc([0, 32, 0], k), "cubes": [
            {"origin": sc([-8, 31, -8], k), "size": sc([16, 1, 16], k), "uv": [0, 32]},
            {"origin": sc([-4, 32, -4], k), "size": sc([8, 5, 8], k), "uv": [0, 50]},
        ]})
    elif cfg["hat"] == "low":
        bones.append({"name": "hat", "parent": "head", "pivot": sc([0, 32, 0], k), "cubes": [
            {"origin": sc([-9, 24.5, -9], k), "size": sc([18, 1, 18], k), "uv": [0, 32]},
            {"origin": sc([-5, 25.5, -5], k), "size": sc([10, 9, 10], k), "uv": [0, 50]},
        ]})
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry." + name,
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": r3(4 * k),
                "visible_bounds_height": r3(4 * k),
                "visible_bounds_offset": [0, r3(1.5 * k), 0],
            },
            "bones": bones,
        }],
    }


# ---------------------------------------------------------------------------------------------
# Animaciones provisorias
# ---------------------------------------------------------------------------------------------
def K(*pairs):
    return {"%.2f" % t: [r3(c) for c in v] for t, v in pairs}


def put(B, bone, channel, frames):
    B.setdefault(bone, {})[channel] = K(*frames)


def swing(B, period, leg, arm, lean, reverse=False):
    h = period / 2.0
    s = -1 if reverse else 1
    put(B, "right_leg", "rotation", [(0, [s * leg, 0, 0]), (h, [-s * leg, 0, 0]), (period, [s * leg, 0, 0])])
    put(B, "left_leg", "rotation", [(0, [-s * leg, 0, 0]), (h, [s * leg, 0, 0]), (period, [-s * leg, 0, 0])])
    put(B, "right_arm", "rotation", [(0, [-s * arm, 0, 0]), (h, [s * arm, 0, 0]), (period, [-s * arm, 0, 0])])
    put(B, "left_arm", "rotation", [(0, [s * arm, 0, 0]), (h, [-s * arm, 0, 0]), (period, [s * arm, 0, 0])])
    if lean:
        put(B, "body", "rotation", [(0, [lean, 0, 0]), (period, [lean, 0, 0])])


def make_animations(name, cfg):
    k = cfg["scale"]
    A = {}

    def add(anim, length, loop, B):
        A["animation.%s.%s" % (name, anim)] = {
            "loop": bool(loop), "animation_length": length, "bones": B,
        }

    wp, wl, wa, wlean = cfg["walk"]
    rp, rl, ra, rlean = cfg["run"]

    for st in cfg["states"]:
        B = {}
        if st == "idle":
            put(B, "body", "position", [(0, [0, 0, 0]), (1.5, [0, 0.4 * k, 0]), (3.0, [0, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [0, 0, 2]), (1.5, [0, 0, 4]), (3.0, [0, 0, 2])])
            add(st, 3.0, True, B)
        elif st == "walk":
            swing(B, wp, wl, wa, wlean)
            add(st, wp, True, B)
        elif st == "run":
            swing(B, rp, rl, ra, rlean)
            add(st, rp, True, B)
        elif st == "chase":
            swing(B, rp, rl, ra, rlean)
            add(st, rp, True, B)
        elif st == "back_away":
            swing(B, 1.0, 25, 15, -8, reverse=True)
            add(st, 1.0, True, B)
        elif st == "sit":
            put(B, "root", "position", [(0, [0, -6 * k, 0]), (2.0, [0, -6 * k, 0])])
            put(B, "right_leg", "rotation", [(0, [-90, 0, 0]), (2.0, [-90, 0, 0])])
            put(B, "left_leg", "rotation", [(0, [-90, 0, 0]), (2.0, [-90, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [-20, 0, 0]), (2.0, [-20, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [-20, 0, 0]), (2.0, [-20, 0, 0])])
            add(st, 2.0, True, B)
        elif st == "sleep":
            put(B, "root", "rotation", [(0, [-90, 0, 0]), (4.0, [-90, 0, 0])])
            put(B, "root", "position", [(0, [0, 2 * k, 0]), (2.0, [0, 2.4 * k, 0]), (4.0, [0, 2 * k, 0])])
            add(st, 4.0, True, B)
        elif st == "cry":
            put(B, "head", "rotation", [(0, [25, 0, 0]), (0.3, [28, 0, 0]), (0.6, [25, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [-110, 0, 0]), (0.6, [-110, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [-110, 0, 0]), (0.6, [-110, 0, 0])])
            put(B, "body", "position", [(0, [-0.4 * k, 0, 0]), (0.3, [0.4 * k, 0, 0]), (0.6, [-0.4 * k, 0, 0])])
            add(st, 0.6, True, B)
        elif st == "stare":
            put(B, "head", "rotation", [(0, [0, 0, 8]), (2.0, [0, 2, 9]), (4.0, [0, 0, 8])])
            add(st, 4.0, True, B)
        elif st == "hide":
            put(B, "root", "position", [(0, [0, -4 * k, 0]), (1.5, [0, -4.4 * k, 0]), (3.0, [0, -4 * k, 0])])
            put(B, "body", "rotation", [(0, [35, 0, 0]), (3.0, [35, 0, 0])])
            put(B, "head", "rotation", [(0, [-25, 0, 0]), (3.0, [-25, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [-45, 0, 0]), (3.0, [-45, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [-45, 0, 0]), (3.0, [-45, 0, 0])])
            add(st, 3.0, True, B)
        elif st == "crawl":
            swing(B, 1.2, 30, 30, 0)
            put(B, "root", "rotation", [(0, [-80, 0, 0]), (1.2, [-80, 0, 0])])
            put(B, "root", "position", [(0, [0, 4 * k, 0]), (1.2, [0, 4 * k, 0])])
            add(st, 1.2, True, B)
        elif st == "ceiling_walk":
            swing(B, wp, wl, wa, 0)
            put(B, "root", "rotation", [(0, [180, 0, 0]), (wp, [180, 0, 0])])
            put(B, "root", "position", [(0, [0, 30 * k, 0]), (wp, [0, 30 * k, 0])])
            add(st, wp, True, B)
        elif st == "crouch":
            put(B, "root", "position", [(0, [0, -4 * k, 0]), (3.0, [0, -4 * k, 0])])
            put(B, "right_leg", "rotation", [(0, [-45, 0, 0]), (3.0, [-45, 0, 0])])
            put(B, "left_leg", "rotation", [(0, [-45, 0, 0]), (3.0, [-45, 0, 0])])
            put(B, "body", "rotation", [(0, [15, 0, 0]), (3.0, [15, 0, 0])])
            add(st, 3.0, True, B)
        elif st == "observe":
            put(B, "head", "rotation", [(0, [0, 0, 0]), (1.0, [0, 35, 0]), (2.0, [0, 0, 0]),
                                        (3.0, [0, -35, 0]), (4.0, [0, 0, 0])])
            add(st, 4.0, True, B)
        elif st == "tremble":
            put(B, "body", "position", [(0, [-0.3 * k, 0, 0]), (0.05, [0.3 * k, 0, 0]), (0.1, [-0.3 * k, 0, 0]),
                                        (0.15, [0.3 * k, 0, 0]), (0.2, [-0.3 * k, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [-25, 0, 0]), (0.2, [-25, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [-25, 0, 0]), (0.2, [-25, 0, 0])])
            add(st, 0.2, True, B)
        else:
            raise SystemExit("estado sin plantilla: " + st)

    for ac in cfg["actions"]:
        B = {}
        if ac == "surprised":
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.15, [-15, 0, 0]), (0.6, [-15, 0, 0]), (0.8, [0, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.15, [-70, 0, 0]), (0.6, [-70, 0, 0]), (0.8, [0, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [0, 0, 0]), (0.15, [-70, 0, 0]), (0.6, [-70, 0, 0]), (0.8, [0, 0, 0])])
            add(ac, 0.8, False, B)
        elif ac == "point":
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.3, [-90, 0, 0]), (1.3, [-90, 0, 0]), (1.6, [0, 0, 0])])
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.3, [0, -10, 0]), (1.3, [0, -10, 0]), (1.6, [0, 0, 0])])
            add(ac, 1.6, False, B)
        elif ac == "scared":
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.2, [-140, 0, 0]), (1.0, [-140, 0, 0]), (1.2, [0, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [0, 0, 0]), (0.2, [-140, 0, 0]), (1.0, [-140, 0, 0]), (1.2, [0, 0, 0])])
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.2, [-10, 0, 0]), (1.0, [-10, 0, 0]), (1.2, [0, 0, 0])])
            add(ac, 1.2, False, B)
        elif ac == "scream":
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.2, [-35, 0, 0]), (1.1, [-35, 0, 0]), (1.4, [0, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.2, [-30, 0, 0]), (1.1, [-30, 0, 0]), (1.4, [0, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [0, 0, 0]), (0.2, [-30, 0, 0]), (1.1, [-30, 0, 0]), (1.4, [0, 0, 0])])
            add(ac, 1.4, False, B)
        elif ac == "attack":
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.2, [-100, 0, 0]), (0.35, [40, 0, 0]), (0.6, [0, 0, 0])])
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.3, [0, 15, 0]), (0.6, [0, 0, 0])])
            add(ac, 0.6, False, B)
        elif ac == "jump":
            put(B, "root", "position", [(0, [0, 0, 0]), (0.3, [0, 8 * k, 0]), (0.7, [0, 0, 0])])
            put(B, "right_leg", "rotation", [(0, [0, 0, 0]), (0.3, [-30, 0, 0]), (0.7, [0, 0, 0])])
            put(B, "left_leg", "rotation", [(0, [0, 0, 0]), (0.3, [-30, 0, 0]), (0.7, [0, 0, 0])])
            add(ac, 0.7, False, B)
        elif ac == "eat":
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.3, [-100, 0, 0]), (0.6, [-80, 0, 0]), (0.9, [-100, 0, 0]),
                                             (1.2, [-80, 0, 0]), (1.6, [0, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [0, 0, 0]), (0.3, [-100, 0, 0]), (0.6, [-80, 0, 0]), (0.9, [-100, 0, 0]),
                                            (1.2, [-80, 0, 0]), (1.6, [0, 0, 0])])
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.3, [10, 0, 0]), (0.6, [4, 0, 0]), (0.9, [10, 0, 0]),
                                        (1.2, [4, 0, 0]), (1.6, [0, 0, 0])])
            add(ac, 1.6, False, B)
        elif ac == "laugh":
            frames_pos = [(0, [0, 0, 0])]
            t = 0.2
            up = True
            while t < 1.8:
                frames_pos.append((t, [0, (0.6 * k if up else 0), 0]))
                up = not up
                t += 0.2
            frames_pos.append((2.0, [0, 0, 0]))
            put(B, "body", "position", frames_pos)
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.2, [-20, 0, 0]), (1.8, [-20, 0, 0]), (2.0, [0, 0, 0])])
            add(ac, 2.0, False, B)
        elif ac == "turn_head":
            put(B, "head", "rotation", [(0, [0, 0, 0]), (1.5, [0, 120, 0]), (2.2, [0, 120, 0]), (3.0, [0, 0, 0])])
            add(ac, 3.0, False, B)
        elif ac == "transform":
            put(B, "body", "scale", [(0, [1, 1, 1]), (1.5, [1.15, 1.3, 1.15]), (3.0, [1, 1, 1])])
            put(B, "body", "rotation", [(0, [0, 0, 0]), (0.75, [10, 0, 5]), (1.5, [-10, 0, -5]),
                                        (2.25, [10, 0, 5]), (3.0, [0, 0, 0])])
            add(ac, 3.0, False, B)
        elif ac == "roar":
            put(B, "head", "rotation", [(0, [0, 0, 0]), (0.4, [-40, 0, 0]), (1.6, [-40, 0, 0]), (2.0, [0, 0, 0])])
            put(B, "body", "rotation", [(0, [0, 0, 0]), (0.4, [-15, 0, 0]), (1.6, [-15, 0, 0]), (2.0, [0, 0, 0])])
            put(B, "right_arm", "rotation", [(0, [0, 0, 0]), (0.4, [-50, 0, 0]), (1.6, [-50, 0, 0]), (2.0, [0, 0, 0])])
            put(B, "left_arm", "rotation", [(0, [0, 0, 0]), (0.4, [-50, 0, 0]), (1.6, [-50, 0, 0]), (2.0, [0, 0, 0])])
            add(ac, 2.0, False, B)
        else:
            raise SystemExit("accion sin plantilla: " + ac)

    if cfg["talk"]:
        B = {}
        put(B, "head", "rotation", [(0, [0, 0, 0]), (0.2, [3, 0, 0]), (0.4, [0, 0, 0]), (0.6, [-2, 0, 0]), (0.8, [0, 0, 0])])
        add("talk", 0.8, True, B)

    return {"format_version": "1.8.0", "animations": A}


# ---------------------------------------------------------------------------------------------
# Texturas provisorias (PNG de 64x64)
# ---------------------------------------------------------------------------------------------
def write_png(path, width, height, rows):
    raw = b"".join(b"\x00" + bytes(c for px in row for c in px) for row in rows)

    def chunk(tag, data):
        body = tag + data
        return struct.pack(">I", len(data)) + body + struct.pack(">I", zlib.crc32(body) & 0xFFFFFFFF)

    png = (b"\x89PNG\r\n\x1a\n"
           + chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
           + chunk(b"IDAT", zlib.compress(raw, 9))
           + chunk(b"IEND", b""))
    with open(path, "wb") as fh:
        fh.write(png)


def make_texture(path, cfg):
    w = h = 64
    straw = (220, 190, 90)
    rows = []
    for y in range(h):
        row = []
        for x in range(w):
            col = cfg["base"]
            if x < 32 and y < 16:
                col = cfg["skin"]
            elif cfg["hat"] == "straw" and y >= 32:
                col = straw
            n = ((x * 7 + y * 13) % 5 - 2) * 3
            row.append((max(0, min(255, col[0] + n)), max(0, min(255, col[1] + n)),
                        max(0, min(255, col[2] + n)), 255))
        rows.append(row)
    write_png(path, w, h, rows)


# ---------------------------------------------------------------------------------------------
# Idiomas (es_ar es la fuente; en_us repite el mismo texto hasta que se traduzca,
# asi cualquier cliente en espanol o ingles ve el texto y no las claves)
# ---------------------------------------------------------------------------------------------
LANG = {
    "entity.pomberito.nico": "Nico",
    "entity.pomberito.pomberito": "Pomberito",
    "entity.pomberito.anciano": "El Anciano",
    "entity.pomberito.criatura_del_monte": "Criatura del Monte",
    "entity.pomberito.corpse": "Animal muerto",
    "speaker.pomberito.nico": "Nico",
    "speaker.pomberito.pomberito": "Pomberito",
    "speaker.pomberito.anciano": "El Anciano",
    "speaker.pomberito.desconocido": "???",
    # Cartel de mision
    "quest.pomberito.header": "MISIÓN",
    "quest.pomberito.rastro.title": "El rastro del Pomberito",
    "quest.pomberito.rastro.obj1": "Seguir a Nico hasta el corral abandonado",
    "quest.pomberito.rastro.obj2": "Investigar el corral",
    "quest.pomberito.aldea.title": "El viejo de la aldea",
    "quest.pomberito.aldea.obj1": "Ir con Nico a la aldea (la historia continúa en la próxima versión)",
    # Acto 1 - La puerta: Nico golpea y cuenta la leyenda
    "dialogue.pomberito.n.door_01": "¡Abrime! ¡Soy yo, Nico!",
    "dialogue.pomberito.n.door_02": "¡Por favor, abrime! Hay algo afuera... y no quiero estar solo.",
    "dialogue.pomberito.n.leg_01": "Perdón por venir a esta hora. No sabía a quién más contarle esto.",
    "dialogue.pomberito.n.leg_02": "¿Sabés quién es el Pombero? Mi abuela me hablaba de él cuando yo era chico.",
    "dialogue.pomberito.n.leg_03": "Un duende bajito y peludo, con sombrero de paja. Vive en el monte y silba de noche.",
    "dialogue.pomberito.n.leg_04": "Decía que si le dejabas tabaco y miel, te dejaba en paz.",
    "dialogue.pomberito.n.leg_05": "Y si no, te asustaba, te escondía las cosas y se llevaba a los animales.",
    "dialogue.pomberito.n.leg_06": "Pero ese es el Pombero de los cuentos. Lo que anda suelto esta noche es otra cosa.",
    "dialogue.pomberito.n.leg_07": "Los viejos lo llamaban el Pomberito: el que cría el monte cuando algo se pudre adentro.",
    "dialogue.pomberito.n.leg_08": "Ese no quiere tabaco ni miel. Quiere miedo... y carne.",
    "dialogue.pomberito.n.leg_09": "Hoy encontré un corral abandonado, con animales muertos por todos lados. Y huellas de pies chiquitos.",
    "dialogue.pomberito.n.leg_10": "Si ya empezó con los animales, después siguen las personas.",
    "dialogue.pomberito.n.leg_11": "Tenemos que averiguar cómo pararlo antes de que amanezca.",
    "dialogue.pomberito.n.leg_12": "Seguime. Y si escuchás un silbido... no mires atrás.",
    # Acto 2 - El rastro: camino al corral
    "dialogue.pomberito.n.trail_01": "Es por acá. Quedate cerca mío.",
    "dialogue.pomberito.n.trail_02": "¿Escuchaste eso? Fue un silbido.",
    "dialogue.pomberito.n.trail_03": "No te des vuelta. Sigamos caminando.",
    "dialogue.pomberito.n.trail_04": "Ahí, entre los árboles... ¿lo viste?",
    "dialogue.pomberito.n.trail_05": "Pará, ya no está. Vamos, falta poco.",
    # Acto 2 - El corral
    "dialogue.pomberito.n.farm_01": "Es acá. Este es el corral.",
    "dialogue.pomberito.n.farm_02": "Mirá cómo quedaron los animales... los destrozó.",
    "dialogue.pomberito.n.farm_03": "Estas huellas son de pies descalzos, chiquitos. Y se van para el monte.",
    "dialogue.pomberito.n.farm_04": "Hay paja tirada por todos lados. Del sombrero, seguro.",
    "dialogue.pomberito.n.farm_05": "¡Las antorchas! ¡Se apagaron todas de golpe!",
    "dialogue.pomberito.n.farm_06": "¡Es él! ¡Está ahí, parado sobre la cerca!",
    "dialogue.pomberito.n.farm_07": "Se rió... se rió como un hombre grande.",
    "dialogue.pomberito.n.farm_08": "Así no podemos enfrentarlo. Tiene que haber alguna forma de debilitarlo.",
    "dialogue.pomberito.n.farm_09": "En la aldea de más allá vive un viejo que sabe de estas cosas. Si es que sigue vivo.",
}


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as fh:
        json.dump(data, fh, ensure_ascii=False, indent=2)
        fh.write("\n")


def write_docs():
    lines = ["# Contrato de animaciones",
             "",
             "Cada personaje necesita un `.animation.json` con **exactamente** estos nombres "
             "(`animation.<modelo>.<id>`) y un `.geo.json` con estos huesos: "
             "`root`, `body`, `head`, `right_arm`, `left_arm`, `right_leg`, `left_leg` "
             "(y `hat` si lleva sombrero).",
             "",
             "- **Estado (bucle)**: se activa con `AnimState` (comando `/pomberito anim state <id>`).",
             "- **Acción (una vez)**: se dispara desde un evento (comando `/pomberito anim action <id>`).",
             "- **talk (bucle)**: se activa sola mientras el personaje habla en un diálogo.",
             "",
             "Los tres grupos corren en controladores separados: **cada grupo debe mover huesos distintos** "
             "(estados: piernas/cuerpo · acciones: brazos/cabeza · talk: cabeza) para que no se pisen.",
             "",
             "Si cambiás el largo de una animación de acción en Blockbench, avisame: el servidor usa esa "
             "duración para sincronizar las escenas.",
             ""]
    for name, cfg in ENTITIES.items():
        lines.append("## %s (`%s`)" % (cfg["label"], name))
        lines.append("")
        lines.append("Archivos: `geo/entity/%s.geo.json`, `animations/entity/%s.animation.json`, "
                     "`textures/entity/%s.png`" % (name, name, name))
        lines.append("")
        lines.append("| Nombre de la animación | Tipo | Qué es |")
        lines.append("|---|---|---|")
        for st in cfg["states"]:
            lines.append("| `animation.%s.%s` | estado (bucle) | %s |" % (name, st, STATE_DESC[st]))
        for ac in cfg["actions"]:
            lines.append("| `animation.%s.%s` | acción (una vez) | %s |" % (name, ac, ACTION_DESC[ac]))
        if cfg["talk"]:
            lines.append("| `animation.%s.talk` | hablar (bucle) | Hablar |" % name)
        lines.append("")
    with open(os.path.join(DOCS, "ANIMACIONES.md"), "w", encoding="utf-8") as fh:
        fh.write("\n".join(lines))


def main():
    lang_only = "--lang" in sys.argv
    if not lang_only:
        for name, cfg in ENTITIES.items():
            write_json(os.path.join(ASSETS, "geo", "entity", name + ".geo.json"), build_geo(name, cfg))
            write_json(os.path.join(ASSETS, "animations", "entity", name + ".animation.json"),
                       make_animations(name, cfg))
            make_texture(os.path.join(ASSETS, "textures", "entity", name + ".png"), cfg)
    write_json(os.path.join(ASSETS, "lang", "es_ar.json"), LANG)
    write_json(os.path.join(ASSETS, "lang", "en_us.json"), LANG)
    os.makedirs(DOCS, exist_ok=True)
    write_docs()
    print("Idiomas y documentos generados." if lang_only else "Recursos generados.")


if __name__ == "__main__":
    main()
