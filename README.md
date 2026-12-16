# Gambler

This Fabric client mod runs on its own and adds a shaft-entry roll wheel plus Pristine gemstone reward popups and effects. When Surveyor is installed, Gambler also registers its custom look as an optional Surveyor extension.

The shaft wheel remains available whether or not Gambler's Surveyor look is selected. Without Surveyor, it detects shafts and corpse results from the in-game scoreboard and tab list. Surveyor is optional; Fabric API is still required.

## Pristine effects

Every `PRISTINE! You found <gem> xN!` chat line becomes a popup plus:

- **Combo counter**: procs within 10s of each other build an `xN COMBO!` that grows and reddens, then shatters when it expires.
- **Rising-pitch sounds**: each proc in a combo plays a pling one semitone higher; bigger procs add a chime or full fanfare.
- **Pop-in animation**: popups overshoot-scale in, shake on spawn, and the number counts up.
- **Rarity tiers**: by amount in one proc (50 uncommon, 100 GREAT, 150 JACKPOT; Flawless/Perfect grade bumps a tier). Higher tiers get gold glow, an outline, screen flash, particles, and rainbow text.
- **Screen flash and vignette**, plus a HUD shake on the biggest procs.
- **Particle burst** in the gem's color.
- **Toast feed** on the right edge with slot-style rolling names; same-gem procs stack.
- **Personal bests**: biggest proc, best combo, best coins/hour (session profit / session time, after 10 min). Saved to `config/surveyor-addon-records.properties`.
- **Milestone banners**: every 100 lifetime pristines, 1M session coins, then every 100M, with fireworks. Every 500 lifetime pristines is a bigger, longer banner with a rainbow band, a particle explosion, a fanfare and a heavier shake.
- **Mining block effects**: sparks and glints fly off the block you are hitting and build up the longer you stay on it, then burst when it breaks. Toggle: *Mining block effects*. The particles are small colored dust: gemstone glass gives that gem's color (ruby red, jade green, ...), other blocks use their own color. Size and colors are the constants at the top of `MiningEffects` and the table in `gemFor`.

Press `O` in-game (or change the key under Controls) for popup settings. **More effects...** has a toggle for every effect above and test buttons. Settings are saved in `config/surveyor-addon.properties`.

The settings screen's **Move GUIs...** opens a drag-and-drop editor that shows every movable overlay at once (mining XP bar, shaft entry, combo, toast feed, record/milestone banner) with a live preview. Drag any of them with the left mouse button, right-click one to reset it, or use **RESET ALL**. **SNAP** locks to screen edges and center lines. Randomly placed Pristine reward popups can't be placed. Positions save automatically to `config/surveyor-addon.properties` as `<name>OffsetX`/`<name>OffsetY` (`comboOffset`, `toastOffset`, `bannerOffset`, `miningXpOffset`, `shaftEntryOffset`); all default to `0`.

Session-coin milestones, coins-per-hour records, and gemstone item icons use Surveyor data and are unavailable when Gambler is running without Surveyor.

Tier thresholds live in `PristineTier`.

## Build

## Surveyor looks

The add-on registers two looks you can pick in Surveyor's settings: **Gambler** (the original casino style) and **Dopamine Rush** (rainbow ring, chasing lights, sparkles, bouncing charms and a candy slot machine that matches the rest of the add-on's screens). The shaft-entry slot machine follows whichever look is selected; use **Shaft wheel look** in the popup settings to force `GAMBLER` or `DOPAMINE`. The standalone wheel (used without Surveyor) uses the rainbow style unless set to `GAMBLER`.

Build with `gradlew build`. The Surveyor API JAR at `../Surveyor/build/libs/skysurveyor-${surveyor_version}.jar` is needed to compile the optional extension integration; it is not required to run Gambler.

## License

See [LICENSE](LICENSE).
