---
name: apexsions-web-craft
description: >-
  Design system, UX guardrails, local SQLite Blade rendering, Playwright
  Dark/Light/Mobile 390px QA workflow, and CSS pitfall checklist strictly for
  the Apexsions Azuriom web frontend and admin theme (Website/themes/apexsions,
  Website/resources/views/admin, Website/plugins/apexsions-bridge/resources/views).
  Use whenever redesigning, styling, auditing, or verifying Apexsions web pages.
---

# Apexsions Web Craft & Visual QA Workflow

## 1. Sovereign RPG Design Contract & Anti-Slop Guardrails
- **Original Identity Only:** Never copy competitor layouts or palettes (e.g., wave dividers or Voltera blue). Use the Apexsions system: `Bricolage Grotesque` (display), `Manrope` (body), `Chivo Mono` (tabular metrics/IPs), Dark `#090C14` / `#101624`, Light `#F8F7F4` / `#FFFFFF`, Radiant Gold `#F5B841` (dark) / `#8A5600` (light), custom pixel-art SVGs in `themes/apexsions/assets/img/pixel/`, and real Minecraft `.webp` scenery.
- **Zero AI Slop:** Never add eyebrow pill badges above `<h1>`, gradient-text headings, em-dashes (`—`), decorative emojis, inline `onclick`/`<script>` blocks in Blade views, or thick `border-top` / `border-left` accent borders on rounded cards (`border-accent-on-rounded`). Run `npx.cmd -y impeccable@latest detect --json --changed` and require `[]` before committing.
- **Navbar & 3D Hero Invariants:**
  - Never place server IP badges or copy blocks inside the top navbar.
  - On 3D character viewers (`SkinView3D`), lock vertical polar angles so users cannot flip the character upside-down, and run automatic multi-phase animation choreography instead of a generic idle spin.
- **Public Leaderboard Rule:** Strictly 2 tables only (Top 10 Level & EXP + Top 10 Saldo Rupiah); never add BattlePass to the web leaderboard; staff/Aetherion excluded automatically.

## 2. Recurring CSS, Dual-Theme & Mobile 390px Pitfalls
- **Flex Column Basis Trap:** When switching a flex row to `flex-direction: column` on mobile (`<= 767px`), always reset `flex: 0 0 auto; width: 100%;` on inputs that used `flex: 1 1 <rem>` on desktop (otherwise `flex-basis` turns into tall vertical input height).
- **Dark Scrim Cards in Light Mode:** Cards that intentionally remain dark in Light Mode (`.apx-lb-kingdom-card`, `.apx-auth-showcase`, `footer.apx-footer`) must explicitly override light-mode dark-ink chip/tag colors under `[data-bs-theme="light"] <card>` to keep WCAG AA contrast.
- **Responsive Multi-Column Tables at 390px:** Fold secondary columns (`Kasta`, `Kerajaan`, `Waktu`) beneath the primary cell on `<= 640px` (`.apx-lb-mobile-pill` + `.apx-col-hide-sm`) and apply `white-space: nowrap` to player names and Rupiah figures so zero columns clip or break letter-by-letter.
- **Mobile Auth Form Priority:** Keep the auth `<form>` first in DOM and swap visual order on desktop (`>= 992px`) with CSS `order`, so mobile keyboards never cover inputs or the submit button. Place password rules/hints above inputs (`aria-describedby`) and sync `:user-invalid` + `aria-invalid` after blur/submit.
- **Public Asset Mirror:** After editing `Website/themes/apexsions/assets/{css,js}/`, copy updated files to `Website/public/assets/themes/apexsions/` before local rendering/Playwright runs (note: `public/build/manifest.json` is gitignored locally and only affects admin `@vite`).

## 3. Local Blade Render & Playwright QA Runbook
1. **Zero-Hang Local Blade Render:** Always set SQLite in-memory before bootstrapping Laravel (`putenv('DB_CONNECTION=sqlite'); putenv('DB_DATABASE=:memory:');`), run core migrations (skipping `*_process_legacy_upgrade.php`), call `themes()->loadTheme('apexsions')`, and register `view()->addNamespace('apexsions-bridge', ...)`. Without SQLite `:memory:`, local PHP hangs waiting on live MySQL.
2. **Fast Playwright Harness:**
   - Serve static HTML + `Website/public/assets` using `socketserver.ThreadingMixIn` + `TCPServer` (`ThreadedTCPServer`) so parallel asset fetches never serialize.
   - Abort slow external telemetry/avatar calls (`mcsrvstat.us`, `mc-heads.net`, `cloudflareinsights`) during local screenshot runs.
   - Set theme via **`localStorage.setItem('apx_theme', 'light'|'dark')`** (underscore `apx_theme`, not `apx-theme`).
3. **Mandatory 3-Mode Verification Matrix:** Capture and inspect every changed page in:
   - **Dark Desktop (`1440x900`)** — verify body `rgb(9, 12, 20)`.
   - **Light Desktop (`1440x900`)** — verify body `rgb(248, 247, 244)`.
   - **Mobile (`390x844`)** — verify `scrollWidth - innerWidth <= 0`, zero JS `pageerror`, and zero clipped columns/inputs.
4. **Delegate Bulk Screenshot Visual QA:** When auditing multiple full-page PNGs (especially in long sessions), delegate visual inspection to a read-only `research` subagent returning text-only defects, fix all critical/high items, and re-verify until `PASS`.
