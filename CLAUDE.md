# Iron's Spellbooks ↔ Pufferfish's Skills compat

NeoForge **1.21.1** mod (Java 21, ModDevGradle, Parchment) that bridges Iron's Spells 'n Spellbooks and Pufferfish's Skills. Metadata is `src/main/templates/META-INF/neoforge.mods.toml`, expanded by `generateModMetadata`. The `puffish_skills` floor is `[0.18,)` (player-targeted unlock/lock events).

## Features

### 1. Skill-gated casting + inscribing

Block a spell cast OR inscription when the player has not unlocked one or more configured Pufferfish skills. The gate fires for every cast source (SPELLBOOK, SCROLL, SWORD, COMMAND, …) since all funnel through `AbstractSpell.attemptInitiateCast`, and separately for `InscribeSpellEvent` at the inscription table.

Authoring: `data/<pack>/spell_skill_requirements/<arbitrary>.json`

```json
{
  "spells": ["irons_spellbooks:fire_arrow", "irons_spellbooks:fire_breath"],
  "requires": [
    {"category": "<cat>", "skill": "<skill_id>"},
    {"category": "<cat>", "skill": "<skill_id_2>"}
  ]
}
```

*Every spell in `spells` requires every skill in `requires`* (AND). The file path is organizational. Multiple rules naming the same spell are unioned. No rule names a spell → no gate for it (opt-in).

### 2. Innate spells

Unlocking a configured Pufferfish skill grants innate access to a spell — castable from a keybind with no spellbook, sword, or scroll. Casts still consume mana and respect cooldown (`CastSource.SPELLBOOK`) and still flow through `SpellPreCastEvent`, so the gate from feature 1 composes naturally.

Authoring: `data/<pack>/innate_spells/<arbitrary>.json` → `{"category": "<cat>", "skill": "<skill_id>", "spell": "<spell_id>", "level": 2}` (`level` optional, default 1).

**Upgrading via chain-of-nodes.** Pufferfish nodes are binary. To level a spell, add several skill nodes granting the same `spell` at rising `level`, chained via `connections.json`. `InnatePool.compose` dedupes by spell id and keeps the **highest** level, so the player sees one entry.

**Keybinds** (rebindable, chosen to avoid ISS defaults):
- **Hold `C`** — open the innate spell wheel; release to select the hovered spell.
- **`X`** — cast the selected spell (once per press; holding does not repeat).
- **Hold `Z` (innate modifier)** — scroll to cycle the selection; press hotbar keys 1–9 to cast innate slots 1–9 instead of switching the hotbar slot (wheel closed, not spectating). While held, a row in the top-left corner shows the castable bound slots left to right with their numbers; empty slots and spells not in the pool are skipped. Every mapping on the same physical key also fires, so rebind it to a key nothing else uses.
- **Toggle wheel** — unbound by default.
- **Cast innate slot 1–9** — unbound by default; cast the spell bound to that slot (only while the wheel is closed; does not change the selected spell).

**The wheel.** There is exactly one wheel. It shows 8 spells per page (`InnateWheelPaging.SPELLS_PER_PAGE`); scroll while it is open to flip pages (wraps; a `< 1 / 3 >` indicator sits under the ring). It opens on the page holding the selected spell. Hovering a wedge highlights it; with the cursor in the centre dead zone nothing is hovered and the selected spell (if on this page) is shown instead. Releasing the hold key, pressing toggle, or clicking selects the hovered spell. Opening a screen (Esc, inventory, chat), F1, or becoming a spectator closes the wheel **without** changing the selection.

**Slot bindings.** With the wheel open, hover a spell on any page and press hotbar key 1–9 to bind it to that slot (same key again clears; a spell lives in at most one slot). Bindings are stored by spell id in the client config (`[InnateSlots] slotSpells`), so they survive pool changes and are shared across worlds. The wheel draws the slot number on each bound icon.

**Badge.** A single slot left of the offhand slot shows the selected innate spell. Client config (`config/irons_spellbooks_pufferfish_compat-client.toml`): `[SelectedInnateSpell] display` (`ALWAYS` / `CONTEXTUAL` = shown for a few seconds after a change/cast then fades out / `NEVER`; case-insensitive), `xOffset`, `yOffset`; `[InnateWheel] ignoreGuiScale`, `ignoreGuiScaleSizeMultiplier` (0.1–10).

### Planned (not implemented yet)

- Skill node reward that grants `+N` to a skill when a spell is cast.

## How the gate works

1. `SpellPreCastEvent` and `InscribeSpellEvent` (both `ICancellableEvent`) fire server-side → `SpellCastGate` / `SpellInscribeGate`.
2. Both call `SkillGateEvaluator.cancelIfMissingRequiredSkill(event, player, spellId, denialKey)`, which reads `SpellSkillRequirements.INSTANCE.requiredSkillsFor(spellId)`.
3. Any required skill for which `PuffishSkillsLookup.hasUnlocked` is false → event canceled + action-bar message.

## How innate spells work

Server:

1. `InnateSpellGrants` (reload listener) holds `Map<SkillKey, InnateSpellGrant>`. Files with `level < 1` are skipped; grants naming a spell missing from the ISS registry are dropped at reload. Both log a warning.
2. `InnatePool.currentPool(player)` = grants whose skill is unlocked, deduped by spell (highest level), sorted by spell id.
3. `InnatePoolSync` pushes `InnatePoolPayload` only when a player's pool differs from the last one sent. Triggers: Pufferfish `SkillsAPI` unlock/lock events (player-targeted, ignored unless the skill grants an innate spell); `OnDatapackSyncEvent` (login → that player; `/reload` → everyone); `PlayerRespawnEvent` (Pufferfish's erase-on-death and `importPlayerData` change skills without firing lock events). The Pufferfish listeners are registered inside `FMLCommonSetupEvent.enqueueWork`, because Pufferfish stores them in a plain `ArrayList` and mod constructors run on parallel loading threads.
4. `CastInnatePayload(spellId)` → `InnateSpellCaster.castIfGranted`: ignores spectators and dead players, looks up the highest-level grant for that spell among the player's unlocked skills (`InnatePool.currentGrantFor`, authoritative), then `attemptInitiateCast(ItemStack.EMPTY, level, world, player, CastSource.SPELLBOOK, true, "innate")` with the level clamped to the spell's `[min, max]`.

Client (everything runs on the client main thread; no synchronization):

1. `InnatePayloadHandler` → `ClientInnateState.replacePool`; the selection follows the selected spell id across resyncs.
2. `InnateInputHandler` — `ClientTickEvent.Pre`: `InnateSpellWheelOverlay.closeIfInterrupted()` runs first (the wheel's open/close state advances on ticks, never in `render`, so it can't get stuck if a frame isn't drawn); then, while the wheel is open, hotbar keys 1–9 bind the hovered spell, or while the innate modifier is held they cast that slot; either way their clicks are consumed before vanilla's `handleKeybinds`, so the hotbar doesn't switch. `ClientTickEvent.Post`: cast key, slot keys and toggle key act once per press (`PressEdgeDetector`), hold key opens/closes the wheel, badge reveal timer ticks. `MouseScrollingEvent`: page flip when the wheel is open, else selection cycling while the modifier is held. `ClientPlayerNetworkEvent.LoggingOut`: closes the wheel and clears the pool.
3. `InnateHudLayers` (`RegisterGuiLayersEvent`) registers `InnateSelectedSpellOverlay` (badge), `InnateSpellWheelOverlay` (wheel) and `InnateHotkeyRowOverlay` (top-left hotkey row while the modifier is held) above all vanilla layers. The badge and wheel are MIT ports of ISS overlays; the wheel's cooldown overlay is not ported because `ClientMagicData` lives outside the `:api` classifier.

## Architecture

```
IronsSpellbooksPufferfishCompat   bootstrap: client config, reload listeners, Pufferfish listener registration

skills/SkillKey                   record (category, skill) + Codec
skills/PuffishSkillsLookup        the Pufferfish read boundary: hasUnlocked(player, SkillKey); unknown skills count as locked and warn once per reload
skills/InnatePoolSync             server → client pool sync, diff-gated; registers the Pufferfish unlock/lock listeners

spells/SpellLookup                the ISS registry boundary: resolve(spellId), castableLevel(spell, level)

requirement/SpellSkillRequirement   record (spells, requiredSkills) + Codec
requirement/SpellSkillRequirements  reload listener at spell_skill_requirements/ → Map<spell, Set<SkillKey>> (union across rules)

innate/InnateSpellGrant           record (spell, level) + StreamCodec
innate/InnateSpellGrants          reload listener at innate_spells/ → Map<SkillKey, InnateSpellGrant>
innate/InnatePool                 currentPool (compose: dedupe by spell, keep highest level, sort) and currentGrantFor(player, spell)

cast/SkillGateEvaluator           cancelIfMissingRequiredSkill — shared by both gates
cast/SpellCastGate                SpellPreCastEvent handler
cast/SpellInscribeGate            InscribeSpellEvent handler
cast/InnateSpellCaster            castIfGranted — server-validated innate cast

network/CastInnatePayload         C→S: cast this spell id
network/InnatePoolPayload         S→C: full pool snapshot
network/CompatPayloads            RegisterPayloadHandlersEvent; handlers run on the main thread (registrar default)

config/ClientConfig               ModConfigSpec (badge, wheel, slot bindings) + INNATE_SLOT_COUNT
config/InnateHudDisplay           ALWAYS | CONTEXTUAL | NEVER

client/ClientInnateState          pool + selected index: replacePool, selectSpell, cycleNext/cyclePrevious, containsSpell
client/InnateWheelPaging          pure page math (page count, wrap, slice, index-on-page)
client/InnateSlotAssignments      slot ↔ spell-id bindings persisted in ClientConfig.SLOT_SPELLS
client/PressEdgeDetector          one-shot key press detection (ignores OS key repeat, catches sub-tick taps)
client/InnateKeybinds             KeyMappings: open/toggle wheel, cast, innate modifier (scroll cycle + hotbar cast), 9 cast slots
client/InnateInputHandler         all key/scroll/logout handling
client/InnatePayloadHandler       client entry point for pool sync
client/hud/InnateHudLayers        layer registration + shared icon atlas location
client/hud/InnateSelectedSpellOverlay  badge
client/hud/InnateSpellWheelOverlay     paged radial wheel
client/hud/InnateHotkeyRowOverlay      top-left row of castable slot spells while the innate modifier is held
```

Asset & code attribution lives in `CREDITS.md`. `assets/.../textures/gui/icons.png` is a verbatim CC-BY-4.0 copy of ISS's atlas.

## Build & run

- `./gradlew build` — compile + test.
- `./gradlew test` — JUnit only. Pure-JVM: no Minecraft bootstrap, so only test classes that avoid registries, rendering, and config values.
- `./gradlew runClient` — dev client; ISS, Pufferfish and their deps come from the `localRuntime` configuration.
- `./gradlew installDevDatapack` — syncs the dev-only test pack `dev/datapack/compat_dev_test/` into every world under `run/saves/` and `run/world/` (create a world first). It adds a 100-point Pufferfish tree `compat_dev:test_mage` covering both gates, chained/over-levelled/gated innate grants, 12 castable innate spells (two wheel pages), and one invalid file per load-time warning. `dev/datapack/README.md` is the in-game test checklist with the expected log lines. `dev/` is outside `src/`, so it never ships; `DevDatapackRequirementsTest` / `DevDatapackInnateSpellsTest` parse it during `build` so the pack can't rot. When you change a datapack format or a warning message, update the pack, its tests and the README checklist together.

## Project conventions

- **Fail closed on skills, loud on everything else.** A rule or grant referencing a missing Pufferfish skill/category treats it as locked (cast blocked, grant withheld) and warns once per reload. Malformed files, empty `spells`/`requires`, `level < 1`, and unknown spell ids are skipped with a warning at reload. A skipped rule gates nothing — check the log after editing a datapack.
- **Narrow mod boundaries.** Pufferfish is touched only in `skills/`. ISS is touched in `spells/SpellLookup` (registry), `cast/` (events + `attemptInitiateCast`), and the `client/hud` overlays (icons, names, mana, `Utils.getAngle`).
- **Client code stays client-only.** `client/` is reached from common code only through the S2C payload handler or `Dist.CLIENT` subscribers. `config/ClientConfig` loads on dedicated servers, so it must not reference `client/` classes.
- **The server is authoritative for casts.** Never trust the client's pool; `castIfGranted` checks the player's unlocked skills itself.
- **`render` only draws.** Wheel state changes (open, close, page) happen in tick or input handlers; `render` computes the hovered spell and draws. Queue-then-blit order matters: wedges go through the buffer source and must be `flush()`ed before icons are blitted.
- **Records for data; codecs next to the record.**
- **Pure logic is package-private and directly tested** (`SpellSkillRequirements.parseAll`, `InnateSpellGrants.parseAll`, `InnatePool.compose`, `ClientInnateState`, `InnateWheelPaging`, `PressEdgeDetector`, the list overloads of `InnateSlotAssignments`). Minecraft/NeoForge-bound shells stay thin.
- **No backwards-compat shims** for code that's never shipped.
- **`CHANGELOG.md` holds only the latest version's changes.** Each version bump replaces the whole file with that release's notes; older notes live in git history. Bump `mod_version` in `gradle.properties` at the same time.

## Gotchas

- **Codec range checks don't reject through `resultOrPartial`.** `Codec.intRange(...)` on the `level` field still yields a usable partial result, so an out-of-range level slips through. Validate explicitly after parsing (`InnateSpellGrants.hasValidLevel`); `rejectsLevelBelowOne` guards this.
- **`KeyMapping.click` fires on OS key repeat.** Using bare `consumeClick` for an action key makes a held key re-trigger; for casts that restarts and cancels long casts in a loop. Action keys go through `PressEdgeDetector` (a click counts only if the key wasn't already down last tick).
- **Keys sharing a physical key all get clicked.** That is why slot *binding* uses only the hotbar keys and the cast-slot keys do nothing while the wheel is open; otherwise a slot key bound to the same key as hotbar N would bind and then clear in one press.
- **Slot lists are re-padded to `INNATE_SLOT_COUNT` on every read**, so a hand-edited `slotSpells` list of the wrong length is harmless.
- **The wheel is a HUD layer, not a `Screen`.** It releases the mouse on open and only re-grabs when no screen is open (`MouseHandler.grabMouse` calls `setScreen(null)`, which would close a screen opened over the wheel). It receives no click events; a click re-grabs the mouse, which the wheel treats as "select hovered" (and it discards the queued use-item click so a right-click select doesn't also place a block).
- **The dead zone is in window pixels**, the ring in GUI units, so the dead zone shrinks relative to the wheel at high GUI scale (inherited from ISS).

## Composition gotcha

If a spell is BOTH in `spell_skill_requirements/` AND granted by `innate_spells/`, the gate still runs. A player granted the spell via skill A but gated on skill B is still blocked. Point the requirement rule at the granting skill if innate access should imply gate-satisfied.

## Reference

`claude_reference/` is gitignored and local-only. `REFERENCE.md` has the slice of both upstream APIs we call. `extracted/` holds ISS 1.21.1-3.15.6 `:api` and Pufferfish **0.17.3** — older than the 0.18 floor, so its unlock/lock event signatures lack the `ServerPlayer` argument we compile against; check the Gradle-cache jar for Pufferfish signatures.

---

# Reusable Engineering Standards

The sections below are project-agnostic. Copy everything from the `---` separator above through the end of this file into any other project's `CLAUDE.md` unchanged to apply the same standards there.

## Code Style

**Never write comments.** No inline `//` comments, no `/* */` blocks, no javadoc, no leading explanatory headers on methods or fields. Code must be self-documenting through naming alone.

- Variable names describe what the value *is* (e.g. `armorCoveragePercent`, not `acp` with a comment).
- Method names describe what they *do* and under what conditions (e.g. `applyMultiplierIfAttackerIsPlayer`, not `applyBonus` with a comment explaining the player check).
- Extract a well-named helper method instead of writing a comment to explain a block.
- Constants get descriptive names that encode their meaning and unit (e.g. `KNIGHTMETAL_BONUS_DAMAGE_AT_FULL_ARMOR`, not `MAX` with a `// 2.0 vs fully-armored target` comment).
- If a name would need a comment to explain it, rename it until it doesn't.

Existing files may still contain comments and javadoc — leave them in place when editing unrelated code, but do not add new ones and prefer to delete obsolete ones when touching the surrounding code.

**Never leave dead code.** No unused methods, fields, classes, parameters, or imports. No "escape hatch" or "just in case" code. No commented-out blocks. If it's not called, delete it — the git history is the archive.

## Code Review

When asked to review code, do a "pass", check for issues, or otherwise audit a recent change, do **two** passes in order:

1. **Self-audit first.** Read the diff yourself. Fix the obvious — dead code, comments, naming, anything that violates the Code Style rules above. Report findings.
2. **Then spawn an independent reviewer** via the `/code-review` skill or a fresh agent. Give it only the diff and the goal, no context about why you made the choices you did. That catches the bugs you would otherwise rationalize away.
3. **Project Problems check** by running a whole project search in the problems / project tab. Have the user download and put this file into the root as a file called  to check. Ask before deploys if we should do this.

Don't skip step 2 because step 1 looked clean — the value of the independent reviewer is exactly that it doesn't share your blind spots.
