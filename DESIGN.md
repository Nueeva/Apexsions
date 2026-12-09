---
name: Apexsions
description: The Peak Civilizations - Original Sovereign Minecraft RPG Portal with 60fps Motion Engineering
dial: "ENERGY 3 / RHYTHM 3 / MOTION 3"
colors:
  canvas-dark: "#090C14"
  surface-dark: "#101624"
  realm-band: "#121520"
  canvas-light: "#F8F7F4"
  surface-light: "#FFFFFF"
  accent-gold: "#F5B841"
  accent-gold-hover: "#FFCA5F"
  accent-gold-ink: "#090C14"
  accent-gold-light-text: "#8A5600"
  text-main-dark: "#F8FAFC"
  text-body-dark: "#D6DEEC"
  text-muted-dark: "#98A4BC"
  text-main-light: "#0F172A"
  text-body-light: "#334155"
  text-muted-light: "#526075"
  status-online-dark: "#4ADE80"
  status-online-solid: "#22C55E"
  status-online-light: "#047857"
  danger-dark: "#FCA5A5"
  danger-light: "#B42318"
typography:
  display:
    fontFamily: "Bricolage Grotesque, -apple-system, BlinkMacSystemFont, sans-serif"
    fontSize: "clamp(2.65rem, 5.4vw, 4.45rem)"
    fontWeight: 800
    lineHeight: 1.02
    letterSpacing: "-0.035em"
  body:
    fontFamily: "Manrope, -apple-system, BlinkMacSystemFont, sans-serif"
    fontSize: "1rem"
    fontWeight: 400
    lineHeight: 1.64
  mono:
    fontFamily: "Chivo Mono, ui-monospace, Consolas, monospace"
    fontSize: "0.86rem"
    fontWeight: 600
rounded:
  xs: "6px"
  sm: "10px"
  md: "14px"
  lg: "20px"
---

# Design System: Apexsions

**North Star:** Original Sovereign Minecraft RPG Portal (`ENERGY 3 / RHYTHM 3 / MOTION 3`) crafted exclusively for Apexsions (*The Peak Civilizations*).

- **Original Palette:** Midnight Obsidian (`#090C14` / `#121520`) in Dark Mode and Sunlit Limestone (`#F8F7F4` / `#FFFFFF`) contrasted with Sovereign Obsidian (`#121520`) in Light Mode, united by Radiant Gold (`#F5B841`, `#8A5600` ink on light) and dynamic kingdom-adaptive auras (Zenithar Sapphire, Solterra Amber, Sylvamoor Emerald).
- **Custom Minecraft Visual Assets & Sculpted Horizons:**
  - **14 Pixel-Art RPG Sprites (`img/pixel/*.svg`):** Crisp 16x16 multi-tone vector sprites rendered with `image-rendering: pixelated`.
  - **Real-Time WebGL 3D Paladin + 3-Kingdom Hero Trio:** Interactive `skinview3d` WebGL Minecraft Paladin (`img/skins/paladin.png`, idle breathing, cursor head-tracking, drag-to-spin 360°, click-to-walk, zero-CLS WebP fallback `img/hero-knight-3d.webp`), flanked by `img/hero-samurai-3d.webp` and `img/hero-mage-3d.webp` in 3-layer spring parallax.
  - **2-Layer Parallax Mountain Peaks Dividers (`.apx-peaks-divider`):** Sculpted dual-ridge Minecraft mountain silhouettes with gold crest rim lines and scroll-linked parallax directly embodying *The Peak Civilizations*.
- **Full 60fps Motion System (`--apx-ease: cubic-bezier(0.23, 1, 0.32, 1)`):**
  1. Real-time WebGL 3D Paladin character (`skinview3d`, pauses cleanly on `Animasi mati`).
  2. Interactive Hero golden ember canvas + Faction-adaptive `#civilizations` particle canvas (Zenithar sapphire-gold starlight, Solterra rising embers, Sylvamoor forest fireflies).
  3. Spring-damped 3-layer Hero Trio mouse parallax + 2-layer Mountain Peak scroll parallax.
  4. Sliding golden underline indicators on Desktop Navbar & Kingdom Tabs + WAAPI `clip-path` image curtain reveal.
  5. Tactile 3D perspective tilt + glare on World Gallery cards, cursor spotlight on 11-Caste rows, and WAAPI Copy-IP golden pixel spark bursts.
- **Mobile 390px Ergonomics:** Proportional mobile H1 (`clamp(2rem, 8.2vw, 2.45rem)`), zero eyebrow pill clutter, clean self-contained Trio Diorama below CTA buttons, horizontal swipe scroll-snap World Gallery, and full `prefers-reduced-motion` + footer `Animasi aktif / mati` toggle.
