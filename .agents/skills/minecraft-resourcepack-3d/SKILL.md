---
name: minecraft-resourcepack-3d
description: >-
  Workflow and craft standards for building, validating, merging, and deploying
  Minecraft Java 1.21.4–26.4+ 3D voxel resource packs in Apexsions (3D Fisch rods,
  36 custom fish models, compact 9px bitmap rank badges, 26.1+ entity texture paths,
  Stellarity font/overlay preservation, and 3D visual pre-verification). Use whenever
  editing scripts/model_3d_builder.py, scripts/build_resource_pack.py,
  scripts/build_custom_fish_pack.py, or publishing Apexsions-RP to CDN.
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
