# Dev test datapack (`compat_dev_test`)

**Dev only.** It lives outside `src/`, so it is never packaged into the mod jar.

It adds a Pufferfish skill tree, **Compat Test Mage** (`compat_dev:test_mage`, 100 points), plus requirement rules and innate grants that exercise every feature and every load-time warning.

## Install

1. Create a world once with `./gradlew runClient`, then quit to the title screen.
2. Run `./gradlew installDevDatapack`. It syncs the pack into every world under `run/saves/` and into `run/world/`. Rerun it after editing the pack.
3. Load the world and run `/reload`, or rejoin.
4. Give yourself a spellbook and some scrolls, and open the skill tree with `/puffish_skills open @s` (or Pufferfish's own key).

`DevDatapackRequirementsTest` and `DevDatapackInnateSpellsTest` parse these files during `./gradlew build`, so a broken pack fails the build.

If the old `apprentice_mage_test` pack is also installed in a world, its rules are unioned with these. Disable it with `/datapack disable "file/apprentice_mage_test"` for clean results.

## Checklist

### Load-time warnings (`run/logs/latest.log`, right after world load or `/reload`)

Each line below should appear once per reload:

- [ ] `Skipping malformed spell_skill_requirements file compat_dev:invalid/missing_requires`
- [ ] `Skipping spell_skill_requirements file compat_dev:invalid/empty_requires: 'spells' and 'requires' must both be non-empty`
- [ ] `... compat_dev:invalid/empty_spells ...` (same message)
- [ ] `spell_skill_requirements names unknown spell 'irons_spellbooks:not_a_real_spell'`
- [ ] `Skipping malformed innate_spell file compat_dev:invalid/missing_spell`
- [ ] `Skipping innate_spell file compat_dev:invalid/level_zero: level 0 is below 1`
- [ ] `Dropping innate_spells grant for skill compat_dev:test_mage/respec: unknown spell 'irons_spellbooks:not_a_real_spell'`
- [ ] `Datapack references unknown Pufferfish skill 'compat_dev:test_mage/skill_that_does_not_exist'` (on first sync)

These appear once per reload, the first time something is checked:

- [ ] `... unknown Pufferfish skill 'compat_dev:test_mage/typo_skill'` (on the first Blight cast)
- [ ] `... unknown Pufferfish skill 'compat_dev:no_such_tree/anything'` (on the first Root cast)

### Cast and inscribe gate

- [ ] Before taking any gate node: **Fireball**, **Fire Breath**, **Cone of Cold**, **Frostwave** and **Ice Block** are blocked from spellbook and scroll casts, with an action-bar message. Inscribing them at the Inscription Table is blocked too.
- [ ] After **Pyromancy**: Fireball casts. Fire Breath is still blocked (it also needs Arcane Focus).
- [ ] After **Arcane Focus**: Fire Breath casts.
- [ ] After **Cryomancy**: Cone of Cold and Frostwave cast. Ice Block casts only once Arcane Focus is also taken.
- [ ] **Blight** (typo skill) and **Root** (unknown category) are always blocked. This is the fail-closed behaviour.
- [ ] **Blood Slash** is never gated, because all of its rules are invalid.

### Innate spells

- [ ] Take **Test Root** → **Innate Hub** → **Firebolt I**. The badge appears left of the offhand slot. `X` casts Firebolt with no spellbook.
- [ ] Take **Firebolt III**. The wheel (hold `C`) shows ONE Firebolt entry at Level 3.
- [ ] Take **Fireball (gated)** without Pyromancy. It shows in the wheel, but casting it is blocked by the gate. After Pyromancy it casts.
- [ ] Take **Magic Missile Lv99**. The wheel shows the spell's max level, with no log spam while the wheel is open.
- [ ] Hold `X` on a long or continuous cast: it casts once and is not cancelled or restarted.

### Wheel behaviour

- [ ] Hold `C`, then press `E`: the inventory opens and stays open with a working cursor, and the selection is unchanged.
- [ ] Hold `C`, hover a spell, press Esc: the wheel closes and the selection is unchanged.
- [ ] Hold `C`, hover a spell, release `C`: that spell is selected.
- [ ] Toggle the wheel open, hover a spell, right-click while holding a block: the spell is selected and the block is not placed.
- [ ] With the wheel open, a horizontal trackpad swipe does not change the hotbar slot.
- [ ] With the cursor in the centre, the selected spell is shown. Releasing `C` there keeps the selection.
- [ ] With F1 (HUD hidden), `C` does not open the wheel or release the cursor.

### Wheel paging (take all 9 paging nodes → 12 spells → 2 pages)

- [ ] The wheel shows 8 spells and `< 1 / 2 >` under the ring. Scrolling flips to a page with 4 spells, and further scrolling wraps around. The hotbar does not change while scrolling.
- [ ] Select a spell on page 2, close the wheel, reopen it: it opens on page 2.
- [ ] On a page that doesn't hold the selected spell, the centre highlights nothing and releasing `C` there keeps the selection.

### Slot hotkeys

- [ ] Bind **Cast innate slot 1** in Controls (for example to numpad 1).
- [ ] Hold `C`, scroll to page 2, hover Teleport, press `1`. The message "Bound Teleport to innate slot 1" appears and a yellow `1` shows on the icon. The hotbar does **not** switch to slot 1.
- [ ] Keep holding `1`: the binding does not flicker on and off.
- [ ] Release `C` and press numpad 1: Teleport casts. The selected spell (badge) does not change.
- [ ] Hover Teleport again and press `1`: the message says it was cleared, and the label disappears.
- [ ] Bind Teleport to 1, then Shield to 1: Teleport loses its label.
- [ ] Bind Teleport to 1, then Teleport to 2: the label changes from `1` to `2`.
- [ ] Cursor in the centre, press `1`: nothing is bound and the hotbar does not switch.
- [ ] With the wheel open, numpad 1 does nothing (slot keys only cast while the wheel is closed).
- [ ] Hold `Z` and press `1`: Teleport casts and the hotbar does **not** switch. Holding `1` casts once. Press `2` (unbound slot): nothing casts, hotbar stays put. Release `Z` and press `2`: the hotbar switches normally.
- [ ] Bind Shield to slot 3, then hold `Z`: the top-left corner shows Teleport `1` then Shield `3`, with no gap for slot 2. Release `Z`: the row disappears. It does not show while the wheel is open, with F1, or in spectator.

### Sync and lifecycle

- [ ] Take **Respec**. Every innate spell disappears from the wheel and badge, and slot keys stop casting.
- [ ] Re-take nodes, run `/kill`, respawn: the pool is intact (or erased, if Pufferfish erase-on-death is on).
- [ ] Remove `firebolt_3.json`, run `installDevDatapack`, then `/reload`. Firebolt drops back to level 1 with no relog.
- [ ] Disconnect and join another world: there is no stale wheel or badge from the previous world.
- [ ] In Spectator mode the badge hides, the wheel won't stay open, and `X` does nothing.
