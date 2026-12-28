---
name: minecraft-resourcepack-3d
description: >-
  Workflow and craft standards for building, validating, merging, and deploying
  Minecraft Java 1.21.4–26.4+ 3D voxel resource packs in Apexsions (48 Pure Roblox
  Fisch V3 fish, 3D Fisch rods & bobbers, sculpted RPG weapons, HMCCosmetics wings/halos,
  multi-frame 20-FPS 3D VFX, native 26.3 emissives, compact 9px bitmap rank badges,
  custom HUDs, 26.1+ entity paths, Stellarity preservation, and pure-PIL visual QA).
  Use whenever editing scripts/model_3d_builder.py, scripts/build_resource_pack.py,
  scripts/build_custom_fish_pack.py, scripts/build_v64_brutal_vfx_pack.py, or publishing
  Apexsions-RP to CDN.
---

# Minecraft 1.21.4–26.4+ 3D Resource Pack Craft (`Apexsions`)

## 1. Minecraft 26.1–26.4+ Entity Texture Relocation (Dual-Path Rule)
- Starting in Minecraft Java **26.1/26.2+**, Mojang relocated fishing bobber entity textures into a dedicated subfolder:
  - Legacy (`1.21.4–1.21.11`): `assets/minecraft/textures/entity/fishing_hook.png`
  - Modern (`26.1–26.4+`): `assets/minecraft/textures/entity/fishing/fishing_hook.png`
- Always write custom entity textures to **both paths** simultaneously, and ensure CDN merge scripts copy the entire `assets/minecraft/textures/entity/` prefix.

## 2. 3D Rod & Item Silhouette Craft (Zero Copy-Paste, Zero Clipping)
- **Distinct Silhouettes per Item:** Never share a copy-paste straight stick template across a series of custom rods or tools; give each item an unmistakable architectural silhouette recognizable in both 1st-person view and hotbar/GUI.
- **First-Person Framing:** Place each item's iconic centerpiece in the upper visible band (`y=8..22`), never buried at `y=4..7` where the bottom of the 1st-person viewport clips it off. Frame `firstperson_righthand` (`scale ~0.48–0.56`, `translation ~[1.4, 0.6..2.0, -1.8]`) so the entire ornament and tip stay on screen.
- **Vanilla Geometry Bounds:** Keep all element `from`/`to` coordinates strictly within `[-16, 32]` and all rotation angles inside `{-45, -22.5, 0, 22.5, 45}`.
- **Mandatory 3D Visual Pre-Verification:** Render a side-by-side 3D projection preview PNG from the generated JSON models and inspect it visually **before** uploading to CDN or restarting the server.

## 3. Compact Bitmap Font Badges (Anti-Collision Chat Metrics)
- Render 2x-retina source sprites at **`height: 9, ascent: 8`** so badges align cleanly with vanilla chat line height without touching vertically across consecutive messages.
- Include a `2px` right advance spacer anchored with an `alpha=2` pixel in the far-right bottom corner so Mojang's `BitmapProvider` does not auto-trim trailing transparent width or collide badges into adjacent `[Lv.X]` tags.

## 4. Dual Item Model Schema & Contract Sync
- Emit **both** modern `assets/minecraft/items/<mat>.json` (`range_dispatch` + `minecraft:fishing_rod/cast` condition) AND legacy `assets/minecraft/models/item/<mat>.json` (`overrides`).
- Run an automated cross-check confirming every `(material, custom-model-data)` pair in `loot.yml` and `rods.yml` matches the RP generator scripts 1:1 before committing.

## 5. Stellarity Merge & Cache-Busting CDN Publish
- When merging onto the live Stellarity base pack (`apexsions-rp-*.zip`), always preserve `overlay_assets_*`, `pack.mcmeta`, and all non-`apexsions:` providers inside `assets/minecraft/font/default.json`.
- Publish under content-addressed filename `apexsions-rp-<sha1[:8]>.zip`, verify `HTTP HEAD 200` + exact `Content-Length`, and update `resource-pack`, `resource-pack-sha1`, and a **fresh deterministic `resource-pack-id` UUID** in `server.properties` so clients always re-download instead of reusing cached packs.

## 6. Rod-Line Alignment, Standalone 3D Bobbers & Overhead Fish Poses
- **Fishing Line Alignment (1st & 3rd Person):** Keep custom 3D rods full-length and angled upward so the vanilla fishing line visually anchors near the rod tip in both 1st-person and 3rd-person views (never short or pitched downward where the line visibly disconnects).
- **Decoupled 3D Bobbers (Fisch Style):** Keep standalone cosmetic bobbers (`Material.CLAY_BALL`, `CMD 2101–2110`) separate from rods so players can choose `AUTO` (rod-matched) or equip cosmetics (`black_hole`, `royal_crown`, `sakura_lantern`, `golden_duck`) rendered via compact `ItemDisplay` (`scale 0.60–0.72`) + particles.
- **Overhead 3D Fish & Crisp Drops:** Angle 3D fish `thirdperson_*` displays so held fish lift cleanly above/in front of the player instead of clipping through the torso, orient `ground` transforms upright, and keep `item-stacking.show-single: false` in `ApexsionsCore` so single dropped 3D fish stay clean without noisy `x1` holograms.

## 7. Sculpted Weapons, Wings & Cosmetics (Alpha-Cutout Planes vs Blocky Cubes)
- **Alpha-Cutout Layered Planes over Blocky Cubes:** For dramatic angel/demon wings, celestial halos, scythes, and ornate blades, paint crisp `64×64`/`128×128` shaded RGBA pixel-art silhouettes onto razor-thin angled planes (`z=7.98..8.02`, mirrored `flip_u`, `rot y ±22.5°/±45°`) paired with subtle 3D hilt/core depth — never stack clunky rectangular cubes.
- **Safe Canvas Tip Margins:** Keep feather tips, horns, and blade edges padded at least `6px` inside the texture canvas (`y >= 6`, `x >= 6`) so no tip clips against `y=0` UV edges (prevents 2px feather clipping like early `Seraphim Wing`).
- **HMCCosmetics Back-Alignment & Centroid Calibration:** Verify each wing model's X-centroid relative to `[8, 8, 8]` (shift asymmetric exports like original `Zero Wings` to center) and calibrate `display.head` (`translation ~[0, -52, 6.2]`, `scale ~1.48–1.62`) so wings sit flush against the player's back without floating.

## 8. Fisch V3 Fish Standard, Native MC 26.3 Emissives & Full-Element Fidelity
- **Pure Roblox Fisch V3 Fish (`CMD 3001–3048`):** Craft all 48 fish species with `128×128` smooth cel-shaded atlases and sculpted multi-part silhouettes (`>= 18` elements for flagship species, curved bodies/fins/glow accents) instead of flat boxes.
- **Native MC `26.1–26.4+` Emissives (Zero OptiFine):** Vanilla Java `26.3` ignores OptiFine `_e.png` / `emissive.properties`. Set `"light_emission": 15, "shade": false` directly on glowing model elements.
- **Full-Element Geometry Preservation:** Never arbitrarily truncate valid high-element models (e.g., `1,159`-element `bl_ravenous_evo`) if every element already obeys `from`/`to` in `[-16, 32]` and legal angles `{-45, -22.5, 0, 22.5, 45}`.

## 9. Multi-Frame 20-FPS 3D VFX, Pure-PIL Visual QA & Immutable Pack Gates
- **Multi-Frame VFX Normalization (`CMD 6101..6357`):** Convert ArmorStand/Samus2002 `display.head` VFX exports into `display.fixed` centered consistently on `[8, 8, 8]` across frames `1..N` (for Bukkit `ItemDisplayTransform.FIXED`), recolor with luminance-preserving HSV tinting (keeping white-hot cores bright), and save PNGs with `optimize=True`.
- **Visual-First Reference & Pure-PIL Textured QA:** Research real visual references before building or overhauling assets. Render **actual textured RGBA projection contact sheets** using pure **PIL + NumPy** (zero `matplotlib` dependency on Windows) and inspect every sheet via `read_file` before uploading to CDN.
- **Immutable Byte-Identity & `24.5 MB` Pack Ceiling:** Assert byte-identity of locked assets before publishing (`12/12` official rank badges `U+E101..U+E10C`, `48/48` Fisch V3 fish, `13/13` `kingdom_hud_v1` sprites, `boss_bar/pink_*` transparent `(0,0)`, `overlay_assets_*`) and keep the final pack zip strictly `< 24,500,000 B` (under Cloudflare Pages' `25 MiB` single-file cap).
