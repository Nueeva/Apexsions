#!/usr/bin/env python3
"""
Converts Blockbench .bbmodel files into GeyserModelEngineExtension input folders
(<out>/<model_id>/{<model_id>.geo.json, <model_id>.animation.json, config.json, <textures>.png}),
matching GeyserExtensionists/GeyserModelEngineBlockbenchPacker 1:1 so BetterModel 3.9
3D animated bosses render natively on Minecraft Bedrock Edition via GeyserModelEngine.
"""

from __future__ import annotations

import argparse
import base64
import io
import json
import math
import re
from pathlib import Path
from typing import Any, Dict, List, Optional, Tuple
from PIL import Image


def texture_key(name: str) -> str:
    return re.sub(r"(\.(png|jpe?g|webp|tga))+$", "", name or "texture", flags=re.IGNORECASE)


def sanitize_key(raw: str) -> str:
    s = re.sub(r"[^a-zA-Z0-9_]", "_", raw.strip())
    return s or "tex"


def parse_vec3(val: Any, default: Tuple[float, float, float] = (0.0, 0.0, 0.0)) -> List[float]:
    if isinstance(val, (list, tuple)) and len(val) >= 3:
        return [float(val[0]), float(val[1]), float(val[2])]
    return [float(default[0]), float(default[1]), float(default[2])]


def is_zero_vec(v: List[float], eps: float = 1e-6) -> bool:
    return all(abs(x) < eps for x in v)


def parse_kf_val(raw_dp: Any) -> List[Any]:
    """Converts Blockbench keyframe data_points[0] {x,y,z} into numeric or Molang [x,y,z]."""
    if isinstance(raw_dp, list) and raw_dp:
        raw_dp = raw_dp[0]
    if not isinstance(raw_dp, dict):
        return [0.0, 0.0, 0.0]
    out: List[Any] = []
    for axis in ("x", "y", "z"):
        v = raw_dp.get(axis, 0)
        if isinstance(v, (int, float)):
            out.append(round(float(v), 4))
        elif isinstance(v, str):
            s = v.strip()
            if not s:
                out.append(0.0)
            else:
                try:
                    out.append(round(float(s), 4))
                except ValueError:
                    out.append(s)
        else:
            out.append(0.0)
    return out


def negate_val(v: Any) -> Any:
    if isinstance(v, (int, float)):
        return round(-float(v), 4) if abs(float(v)) > 1e-6 else 0.0
    if isinstance(v, str):
        return f"-({v})"
    return v


def convert_bbmodel(bbmodel_path: Path, out_root: Path, model_id: Optional[str] = None) -> Dict[str, Any]:
    data = json.loads(bbmodel_path.read_text(encoding="utf-8", errors="ignore"))
    mid = (model_id or bbmodel_path.stem).lower().strip()
    out_dir = out_root / mid
    out_dir.mkdir(parents=True, exist_ok=True)

    res = data.get("resolution") or {}
    proj_tw = int(res.get("width", 16) or 16)
    proj_th = int(res.get("height", 16) or 16)

    # 1. Extract embedded textures
    raw_textures = data.get("textures") or []
    tex_by_idx: Dict[int, Dict[str, Any]] = {}
    tex_by_uuid: Dict[str, Dict[str, Any]] = {}
    tex_by_name: Dict[str, Dict[str, Any]] = {}

    model_config: Dict[str, Any] = {
        "head_rotation": True,
        "material": "entity_alphatest_change_color_one_sided",
        "blend_transition": True,
        "per_texture_uv_size": {},
        "binding_bones": {},
        "anim_textures": {},
    }

    for idx, t in enumerate(raw_textures):
        raw_name = t.get("name") or f"texture_{idx}.png"
        tkey = texture_key(raw_name)
        src = t.get("source", "")
        png_bytes = b""
        if isinstance(src, str) and "," in src:
            png_bytes = base64.b64decode(src.split(",", 1)[1])
        img_w = int(t.get("width") or proj_tw)
        img_h = int(t.get("height") or proj_th)
        if png_bytes:
            im = Image.open(io.BytesIO(png_bytes)).convert("RGBA")
            img_w, img_h = im.size
            (out_dir / f"{tkey}.png").write_bytes(png_bytes)

        uv_w = int(t.get("uv_width") or proj_tw)
        uv_h = int(t.get("uv_height") or proj_th)
        model_config["per_texture_uv_size"][tkey] = [uv_w, uv_h]

        frame_count = int(t.get("frame_count") or 0)
        if frame_count <= 1 and img_w > 0 and img_h > img_w and (img_h % img_w == 0) and uv_h == img_w:
            frame_count = img_h // img_w
        if frame_count > 1:
            ft = float(t.get("frame_time") or 1)
            fps = max(1, int(round(20.0 / ft))) if ft > 0 else 7
            model_config["anim_textures"][tkey] = {"frames": frame_count, "fps": fps}

        info = {"idx": idx, "uuid": t.get("uuid", ""), "name": raw_name, "key": tkey, "uv_w": uv_w, "uv_h": uv_h}
        tex_by_idx[idx] = info
        if info["uuid"]:
            tex_by_uuid[info["uuid"]] = info
        tex_by_name[raw_name] = info

    def resolve_tex(tex_ref: Any) -> Optional[Dict[str, Any]]:
        if tex_ref is None or tex_ref is False:
            return None
        if isinstance(tex_ref, int):
            tinfo = tex_by_idx.get(tex_ref)
        elif isinstance(tex_ref, str):
            tinfo = tex_by_uuid.get(tex_ref)
            if tinfo is None and tex_ref.isdigit():
                tinfo = tex_by_idx.get(int(tex_ref))
        else:
            return None
        if not tinfo:
            return None
        base_name = tinfo["name"].replace("_e.png", ".png")
        return tex_by_name.get(base_name, tinfo)

    # 2. Index elements by UUID
    el_by_uuid: Dict[str, Dict[str, Any]] = {}
    has_face_rot = False
    min_x, min_y, min_z = 1e9, 1e9, 1e9
    max_x, max_y, max_z = -1e9, -1e9, -1e9

    for el in data.get("elements") or []:
        if el.get("uuid"):
            el_by_uuid[el["uuid"]] = el
        if el.get("type", "cube") == "cube" and el.get("export", True) is not False:
            f = parse_vec3(el.get("from"))
            t = parse_vec3(el.get("to"))
            min_x, max_x = min(min_x, f[0], t[0]), max(max_x, f[0], t[0])
            min_y, max_y = min(min_y, f[1], t[1]), max(max_y, f[1], t[1])
            min_z, max_z = min(min_z, f[2], t[2]), max(max_z, f[2], t[2])
            for fv in (el.get("faces") or {}).values():
                if isinstance(fv, dict) and fv.get("rotation"):
                    has_face_rot = True

    def compile_cube(cube: Dict[str, Any], keep_faces: Optional[set] = None) -> Dict[str, Any]:
        f = parse_vec3(cube.get("from"))
        t = parse_vec3(cube.get("to"))
        size = [round(t[0] - f[0], 4), round(t[1] - f[1], 4), round(t[2] - f[2], 4)]
        origin = [round(-(f[0] + size[0]), 4), round(f[1], 4), round(f[2], 4)]
        tpl: Dict[str, Any] = {"origin": origin, "size": size}

        inflate = float(cube.get("inflate") or 0.0)
        if abs(inflate) > 1e-6:
            tpl["inflate"] = round(inflate, 4)

        rot = parse_vec3(cube.get("rotation"))
        if not is_zero_vec(rot):
            piv = parse_vec3(cube.get("origin"))
            tpl["pivot"] = [round(-piv[0], 4), round(piv[1], 4), round(piv[2], 4)]
            tpl["rotation"] = [round(-rot[0], 4), round(-rot[1], 4), round(rot[2], 4)]

        uv_map: Dict[str, Any] = {}
        for fk, fv in (cube.get("faces") or {}).items():
            if not isinstance(fv, dict):
                continue
            if keep_faces is not None and fk not in keep_faces:
                continue
            if resolve_tex(fv.get("texture")) is None:
                continue
            raw_uv = fv.get("uv") or [0, 0, 0, 0]
            u0, v0, u1, v1 = [float(c) for c in raw_uv[:4]]
            us, vs = u1 - u0, v1 - v0
            if fk in ("up", "down"):
                u0, v0 = u0 + us, v0 + vs
                us, vs = -us, -vs
            face_entry: Dict[str, Any] = {
                "uv": [round(u0, 4), round(v0, 4)],
                "uv_size": [round(us, 4), round(vs, 4)],
            }
            if fv.get("rotation"):
                face_entry["uv_rotation"] = int(fv["rotation"])
            uv_map[fk] = face_entry
        tpl["uv"] = uv_map
        return tpl

    # 3. Walk outliner hierarchy into Bedrock bones
    bones: List[Dict[str, Any]] = []
    has_head_bone = False

    def walk_group(node: Dict[str, Any], parent_name: Optional[str]) -> None:
        nonlocal has_head_bone
        if node.get("export", True) is False:
            return
        gname = str(node.get("name") or "bone")
        if gname.startswith("b_"):
            return
        if gname.startswith("h_") or gname.startswith("hi_"):
            has_head_bone = True

        piv = parse_vec3(node.get("origin"))
        bone: Dict[str, Any] = {
            "name": gname,
            "pivot": [round(-piv[0], 4), round(piv[1], 4), round(piv[2], 4)],
        }
        if parent_name:
            bone["parent"] = parent_name
        grot = parse_vec3(node.get("rotation"))
        if not is_zero_vec(grot):
            bone["rotation"] = [round(-grot[0], 4), round(-grot[1], 4), round(grot[2], 4)]

        textures_cubes: Dict[str, Dict[str, Any]] = {}
        child_groups: List[Dict[str, Any]] = []

        for ch in node.get("children") or []:
            if isinstance(ch, dict):
                child_groups.append(ch)
            elif isinstance(ch, str) and ch in el_by_uuid:
                el = el_by_uuid[ch]
                if el.get("export", True) is False or el.get("type", "cube") != "cube":
                    continue
                faces_by_tex: Dict[str, set] = {}
                for fk, fv in (el.get("faces") or {}).items():
                    if not isinstance(fv, dict):
                        continue
                    tinfo = resolve_tex(fv.get("texture"))
                    if tinfo:
                        faces_by_tex.setdefault(tinfo["key"], set()).add(fk)
                if not faces_by_tex:
                    continue
                split_by_face = len(faces_by_tex) > 1
                for tkey, fset in faces_by_tex.items():
                    tpl = compile_cube(el, keep_faces=fset if split_by_face else None)
                    if not tpl["uv"]:
                        continue
                    if tkey not in textures_cubes:
                        sub_name = f"uv_{gname}{len(textures_cubes)}"
                        textures_cubes[tkey] = {
                            "name": sub_name,
                            "pivot": [0, 0, 0],
                            "parent": gname,
                            "cubes": [],
                        }
                    textures_cubes[tkey]["cubes"].append(tpl)

        bones.append(bone)
        if len(textures_cubes) == 1:
            only_key, only_entry = next(iter(textures_cubes.items()))
            bone["cubes"] = only_entry["cubes"]
            model_config["binding_bones"].setdefault(only_key, []).append(gname)
        elif len(textures_cubes) > 1:
            for tkey, sub_bone in textures_cubes.items():
                bones.append(sub_bone)
                model_config["binding_bones"].setdefault(tkey, []).append(sub_bone["name"])

        for cg in child_groups:
            walk_group(cg, gname)

    # Catch any loose root cubes under bb_main
    root_loose: List[str] = []
    root_groups: List[Dict[str, Any]] = []
    for entry in data.get("outliner") or []:
        if isinstance(entry, dict):
            root_groups.append(entry)
        elif isinstance(entry, str) and entry in el_by_uuid:
            root_loose.append(entry)
    if root_loose:
        walk_group({"name": "bb_main", "origin": [0, 0, 0], "rotation": [0, 0, 0], "children": root_loose}, None)
    for rg in root_groups:
        walk_group(rg, None)

    # Visible bounds
    if min_x < 1e8:
        radius = max(abs(max_x) + 8, abs(min_x) + 8, abs(max_z) + 8, abs(min_z) + 8)
        vb_w = max(2, int(math.ceil((radius * 2) / 16.0)))
        y_min = math.floor(min_y / 16.0)
        y_max = math.ceil(max_y / 16.0)
        vb_h = max(2, int(y_max - y_min))
        vb_y = round((y_max + y_min) / 2.0, 2)
    else:
        vb_w, vb_h, vb_y = 4, 4, 1.5

    geo_doc = {
        "format_version": "1.21.0" if has_face_rot else "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": f"geometry.{mid}",
                    "texture_width": proj_tw,
                    "texture_height": proj_th,
                    "visible_bounds_width": vb_w,
                    "visible_bounds_height": vb_h,
                    "visible_bounds_offset": [0, vb_y, 0],
                },
                "bones": bones,
            }
        ],
    }
    (out_dir / f"{mid}.geo.json").write_text(json.dumps(geo_doc, separators=(",", ":")), encoding="utf-8")

    # 4. Compile Bedrock animations
    anims_out: Dict[str, Any] = {}
    for anim in data.get("animations") or []:
        aname = str(anim.get("name") or "").strip()
        if not aname:
            continue
        a_obj: Dict[str, Any] = {}
        loop_mode = anim.get("loop")
        if loop_mode == "loop":
            a_obj["loop"] = True
        elif loop_mode == "hold":
            a_obj["loop"] = "hold_on_last_frame"
        length = float(anim.get("length") or 0.0)
        if length > 0:
            a_obj["animation_length"] = round(length, 4)

        bones_anim: Dict[str, Any] = {}
        for _, animator in (anim.get("animators") or {}).items():
            if not isinstance(animator, dict) or animator.get("type", "bone") != "bone":
                continue
            bname = str(animator.get("name") or "").strip()
            if not bname or bname.startswith("b_"):
                continue
            kfs = animator.get("keyframes") or []
            by_chan: Dict[str, List[Tuple[float, List[Any], str]]] = {}
            for kf in kfs:
                ch = kf.get("channel")
                if ch not in ("rotation", "position", "scale"):
                    continue
                t_sec = round(float(kf.get("time") or 0.0), 4)
                vec = parse_kf_val(kf.get("data_points"))
                if ch == "rotation":
                    vec = [negate_val(vec[0]), negate_val(vec[1]), vec[2]]
                elif ch == "position":
                    vec = [negate_val(vec[0]), vec[1], vec[2]]
                interp = str(kf.get("interpolation") or "linear")
                by_chan.setdefault(ch, []).append((t_sec, vec, interp))

            b_entry: Dict[str, Any] = {}
            for ch, items in by_chan.items():
                items.sort(key=lambda x: x[0])
                if len(items) == 1 and items[0][0] == 0.0:
                    b_entry[ch] = items[0][1]
                else:
                    ch_map: Dict[str, Any] = {}
                    for t_sec, vec, interp in items:
                        t_key = f"{t_sec:.4f}".rstrip("0").rstrip(".") or "0.0"
                        if interp == "catmullrom":
                            ch_map[t_key] = {"post": vec, "lerp_mode": "catmullrom"}
                        else:
                            ch_map[t_key] = vec
                    b_entry[ch] = ch_map
            if b_entry:
                bones_anim[bname] = b_entry

        if bones_anim:
            a_obj["bones"] = bones_anim
        anims_out[aname] = a_obj

    if anims_out or has_head_bone:
        anim_doc = {"format_version": "1.8.0", "animations": anims_out}
        (out_dir / f"{mid}.animation.json").write_text(json.dumps(anim_doc, separators=(",", ":")), encoding="utf-8")

    (out_dir / "config.json").write_text(json.dumps(model_config, indent=2), encoding="utf-8")
    return {
        "model_id": mid,
        "bones": len(bones),
        "textures": len(model_config["per_texture_uv_size"]),
        "animations": len(anims_out),
        "binding_bones": {k: len(v) for k, v in model_config["binding_bones"].items()},
    }


def main():
    p = argparse.ArgumentParser(description="Convert .bbmodel files into GeyserModelEngineExtension input directories")
    p.add_argument("--in-dir", required=True, help="Directory containing .bbmodel files (searched recursively)")
    p.add_argument("--out-dir", required=True, help="Output directory for GeyserModelEngineExtension input folders")
    args = p.parse_args()

    in_dir = Path(args.in_dir)
    out_dir = Path(args.out_dir)
    results = []
    for bb in sorted(in_dir.rglob("*.bbmodel")):
        results.append(convert_bbmodel(bb, out_dir))
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    main()
