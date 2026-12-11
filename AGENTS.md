# AGENTS.md — Universal Coding Agent Guidelines (`Nueeva/Apexsions`)

> Universal engineering, safety, and verification rules for any AI coding agent working in this repository.
> Project-specific baseline, plugin inventory, ranks, and live infrastructure belong in `GEMINI.md` (complementary, never duplicated).

---

## 1. Instruction Hierarchy & Scope

When rules conflict, follow this order:
1. Platform/system safety boundaries.
2. Explicit user request in the current turn.
3. Repository safety, security, and persistent data integrity.
4. `GEMINI.md` (Apexsions-specific contract).
5. This `AGENTS.md` (universal engineering rules).
6. Existing architecture and codebase conventions.

Work strictly inside this repository root. Never inspect unrelated projects, modify external OS/server folders, or silently overwrite another developer's work. Keep edits scoped tightly to the task.

---

## 2. Read Before Changing (Semantic Search First)

Follow **Search -> Understand -> Reuse -> Extend -> Create only if necessary**. Never assume or rewrite working systems blindly.

File discovery order (both `Minecraft/` Java and `Website/` PHP):
1. **Knowledge Graph:** `graphify query "<concept>"` / `graphify path "<A>" "<B>"` against `graphify-out/`.
2. **Targeted search:** grep/ripgrep scoped to the relevant subfolder and file type.
3. **Targeted read:** read focused 20–60 line windows instead of dumping entire large files.
4. After code modifications, refresh the local AST graph with `graphify update .`.

Before adding any service, manager, repository, listener, command, event, or dependency, verify no equivalent already exists.

---

## 3. Git Safety & Multi-Developer Workflow

Before editing code:
```powershell
git status --short
git fetch origin
git log HEAD..origin/main --oneline
```
Fast-forward (`git pull --ff-only origin main`) only if the working tree is clean. Never discard work with `git reset --hard`, `git clean -fd`, `git restore`, or `git checkout -- <file>`, never force-push shared branches, and never stage blindly with `git add -A`.

- **`[GIT SAFETY]` (No Direct Push to Main):** NEVER push directly to `main` or `master`. Work on isolated branches (`feat/*`, `fix/*`, `docs/*`, `audit/*`) and submit via PR. The ONLY exception is when the user explicitly requests pushing to `main` in the current turn.
- Review `git status --short`, `git diff --check`, and `git diff` before committing, and re-fetch `origin` before pushing.

---

## 4. Verification, Evidence & Honesty Gates

- **`[EVIDENCE PER CLAIM]`:** Every `VERIFIED` claim must cite concrete proof (commit SHA, verbatim command/test output, or exact `file:line`). Claims without proof default to `UNVERIFIED` or `PARTIAL`.
- **`[TEST INTEGRITY]`:** Never weaken or delete assertions to pass failing tests. Report `git diff <base>..<head>` on test directories (`Minecraft/plugins/*/src/test/`, `Website/tests/`); any change to existing tests requires line-by-line justification.
- **`[BEHAVIOR & COVERAGE HONESTY]`:** Test end-to-end behavior (not trivial library wrappers) using actual project tooling:
  - Java/Paper plugins: Maven Surefire / JUnit 5 (`mvn -f Minecraft/plugins/<Plugin>/pom.xml test -o`).
  - Azuriom/Laravel web: `php -l` syntax checks and PHPUnit (`php artisan test` / `phpunit`).
  - Always state exact test counts, untested modified paths, and environment boundaries (e.g., local SQLite/Mockito vs live Paper 26.3 / production MySQL).
- **`[SELF-AUDIT LOOP]`:** Before delivering any audit or fix report, self-audit for unevidenced claims, uncommitted files, leaked secrets, or tampered tests. Never push during self-audit.

---

## 5. Architecture, Threading, Persistence & Security

- **Module Boundaries:** Communicate across plugins only through public SPI/Provider APIs (`*Provider.get()`, `*API`, custom events). Never import another plugin's internal implementation or access its private tables directly. Zero circular dependencies.
- **Main Thread vs Async:** Never perform blocking DB, file, or HTTP I/O on the Minecraft main thread. Perform I/O asynchronously (`CompletableFuture` / async scheduler), then hop back to the main/region thread for Bukkit/Paper state mutations.
- **Paper Lifecycle & Teleport Safety (MANDATORY):**
  - **NEVER schedule Bukkit/Paper tasks inside `onDisable()`:** Calling `runTask*` while `!plugin.isEnabled()` throws `IllegalPluginAccessException` and aborts remaining shutdown steps (player flush, grave save, HikariCP shutdown). Always flush synchronously (`saveCooldownsSync()`, `flushAll()`) and wrap each component in `safeShutdown(...)` (`try/catch Throwable`).
  - **NEVER mount entities via `player.addPassenger(...)`:** Paper rejects `Entity#teleport` and `Entity#teleportAsync` (breaking `/lobby`, `/mvtp`, `/home`, `/tpa`, `/spawn`, and portals) before `PlayerTeleportEvent` fires whenever a player has passengers. Use floating `TextDisplay` entities tracked via `setTeleportDuration(...)` interpolation.
- **Database & Transactions:** Use existing HikariCP repositories with parameterized queries and `try-with-resources`. Wrap economy, shop, trade, auction, and crate mutations in atomic transactions with in-memory/state guards against race conditions and duplication. Migrate schemas safely; never wipe persistent player data.
- **Security:** Treat all external inputs (commands, chat, MiniMessage, GUI, HTTP, config) as untrusted. Bind user text with `Placeholder.unparsed(...)` (never raw MiniMessage concatenation). NEVER hardcode or commit API keys, passwords, tokens, or live secrets—this repository is **public**.
- **Command & GUI Synchronization:** Whenever a command is added, changed, or removed, audit and update Master/Sub Admin GUIs, user GUIs, `onTabComplete`, help messages, and `docs/placeholders/`.

---

## 6. Cloud-First Build, Deploy & Resource Conservation

- **Cloud-First CI (Zero Laptop Lag):** Offload Maven builds, tests, shading, and 24MB+ JAR transfers to **GitHub Actions** (`.github/workflows/build.yml`). Do **NOT** run full multi-plugin Maven builds (`build.ps1 -All` / full `mvn clean package`) on the local laptop when CI is available.
- **Direct Pull / Staging:** GitHub Actions publishes rolling release `plugins-latest` and stages changed JARs straight to Raznar `/plugins/update/` (or pull via `python scripts/cloud_deploy.py pull <Plugin>` with zero local bandwidth). VPS web updates pull directly from GitHub via `scripts/vps_sync_web.sh`.
- **Live Restart Gate:** Never restart the live Minecraft server while players are online without explicit user approval. Never deploy unvalidated code.
- **Token & Quota Conservation:**
  - Avoid headless browser / Playwright loops; use code inspection, `php -l`, targeted unit tests, or concise HTTP probes unless browser verification is explicitly requested.
  - Bound file reads (20–60 lines), filter searches by folder/extension, limit noisy terminal output (`--short`, `--stat`, `Select-Object -First 30`), batch related edits atomically, and keep reports concise.

---

## 7. Documentation Responsibilities

Update only documentation genuinely affected by behavioral, API, command, config, placeholder, or infrastructure changes:
- `AGENTS.md`: Universal agent engineering rules.
- `GEMINI.md`: Apexsions project contract, plugin/rank baseline, and live infra conventions.
- `README.md`: Human onboarding and quickstart overview.
- `DOKUMENTASI.md`: Master technical manual.
- `docs/` & `docs/placeholders/`: Subsystem architecture, API references, and per-plugin PlaceholderAPI catalogs (must stay 100% synced with code).
