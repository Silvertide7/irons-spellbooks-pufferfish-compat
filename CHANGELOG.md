## 1.3.0
---
### New
- The innate spell wheel now pages at 8 spells; scroll while it is open to flip pages, with a page indicator under the ring
- 9 innate spell hotkeys ("Cast innate slot 1–9", unbound by default): hover a spell in the wheel and press 1–9 to bind it to that slot, press again to clear it; bound slots show their number on the wheel
- Datapack mistakes are now reported in the log at load: empty `spells`/`requires` lists, innate levels below 1, and unknown spell ids

### Fixes
- Holding the cast key no longer cancels and restarts long or continuous spells
- Opening the inventory, chat or pause menu while the wheel is open no longer closes that menu instantly, and no longer changes your selected spell
- Right-clicking to pick a spell in the wheel no longer also uses the held item
- Scrolling with the wheel open no longer changes the hotbar slot
- The wheel no longer opens invisibly when the HUD is hidden (F1)
- Spectators and dead players can no longer cast innate spells
- Innate spells now resync after respawning, so Pufferfish's erase-on-death and data imports are reflected immediately
- The wheel and selected spell are cleared when leaving a world
- A datapack typo in a skill name now logs one warning per reload instead of one per cast
- Innate grants above a spell's max level are capped silently instead of logging every frame
- The wheel size multiplier is now limited to 0.1–10
