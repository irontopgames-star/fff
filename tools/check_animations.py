#!/usr/bin/env python3
"""
Verifica que los archivos de animacion coincidan con el codigo Java.
Util despues de reemplazar los modelos/animaciones provisorios por los de Blockbench.

Revisa, para cada personaje:
  - que existan geo, animations y textura;
  - que cada animacion que el Java espera exista en el .animation.json (y que no sobren nombres);
  - que los huesos que usan las animaciones existan en el modelo;
  - que la duracion de cada accion (animation_length) coincida con ActionAnim.java.

Uso:   python3 tools/check_animations.py
"""
import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
JAVA = os.path.join(ROOT, "src", "main", "java", "com", "pomberito")
ASSETS = os.path.join(ROOT, "src", "main", "resources", "assets", "pomberito")

ENTITY_CLASSES = {
    "nico": "NicoEntity",
    "pomberito": "PomberitoEntity",
    "anciano": "AncianoEntity",
    "criatura_del_monte": "CriaturaDelMonteEntity",
}


def read(path):
    with open(path, encoding="utf-8") as fh:
        return fh.read()


def main():
    states = dict(re.findall(r'^\s*([A-Z_]+)\("([a-z_]+)"\)', read(os.path.join(JAVA, "anim", "AnimState.java")), re.M))
    actions = {name: (aid, int(ticks)) for name, aid, ticks in
               re.findall(r'^\s*([A-Z_]+)\("([a-z_]+)",\s*(\d+)\)', read(os.path.join(JAVA, "anim", "ActionAnim.java")), re.M)}
    ok = True

    for model, cls in ENTITY_CLASSES.items():
        src = read(os.path.join(JAVA, "entity", cls + ".java"))
        state_names = re.findall(r"AnimState\.([A-Z_]+)", src.split("ACTIONS")[0])
        action_names = re.findall(r"ActionAnim\.([A-Z_]+)", src)
        has_talk = not re.search(r"supportsTalk\(\)\s*\{\s*return false", src)

        expected = {"animation.%s.%s" % (model, states[s]) for s in state_names if s != "AUTO"}
        expected |= {"animation.%s.%s" % (model, actions[a][0]) for a in action_names}
        if has_talk:
            expected.add("animation.%s.talk" % model)

        paths = {
            "geo": os.path.join(ASSETS, "geo", "entity", model + ".geo.json"),
            "animaciones": os.path.join(ASSETS, "animations", "entity", model + ".animation.json"),
            "textura": os.path.join(ASSETS, "textures", "entity", model + ".png"),
        }
        print("== %s" % model)
        for label, path in paths.items():
            if not os.path.exists(path):
                print("   FALTA %s: %s" % (label, os.path.relpath(path, ROOT)))
                ok = False
        if not all(os.path.exists(p) for p in paths.values()):
            continue

        anim_data = json.loads(read(paths["animaciones"]))["animations"]
        found = set(anim_data)
        for name in sorted(expected - found):
            print("   FALTA animacion: %s" % name)
            ok = False
        for name in sorted(found - expected):
            print("   (sobra, el codigo no la usa: %s)" % name)

        bones = {b["name"] for b in json.loads(read(paths["geo"]))["minecraft:geometry"][0]["bones"]}
        used = {b for a in anim_data.values() for b in a.get("bones", {})}
        for bone in sorted(used - bones):
            print("   hueso usado en animaciones pero ausente en el modelo: %s" % bone)
            ok = False

        for a in action_names:
            aid, ticks = actions[a]
            key = "animation.%s.%s" % (model, aid)
            if key in anim_data:
                real = round(anim_data[key].get("animation_length", 0) * 20)
                if real != ticks:
                    print("   DURACION: %s dura %d ticks en el .animation.json pero ActionAnim.%s dice %d" % (key, real, a, ticks))
                    ok = False

    print("\nTODO OK" if ok else "\nHAY PROBLEMAS (ver arriba)")
    return 0 if ok else 1


if __name__ == "__main__":
    sys.exit(main())
