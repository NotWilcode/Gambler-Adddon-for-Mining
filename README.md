# Gambler

This Fabric client mod runs on its own and adds a shaft-entry roll wheel plus Pristine gemstone reward popups and effects. When Surveyor is installed, Gambler also registers its custom look as an optional Surveyor extension.

The shaft wheel remains available whether or not Gambler's Surveyor look is selected. Without Surveyor, it detects shafts and corpse results from the in-game scoreboard and tab list. Surveyor is optional; Fabric API is still required.

## Zen mode

Press `K` (rebindable under Controls), or use the switch at the top of the `O` screen. It turns off popups, sounds, flashes, shake, particles, combo, toasts, banners, the XP bar, the shaft wheel and Gambler's Surveyor look. A small muted corner readout shows session time, pristines, gems, mining level and your current goal. Your effect settings are kept for when you switch it off.

## Session goals

Goals alternate between a number of pristine procs and a number of gems, for any gem type, and get bigger each time you finish one. They reset when the game restarts. Toggle: *Session goals*.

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

## Surveyor looks

Surveyor 0.30 has no add-on API for looks, so Gambler overrides Surveyor's look code directly with two small mixins (`LiveLooksMixin`, `EntryTitleOverlayMixin`). They only load when Surveyor is installed.

Press `O`, then use **Surveyor GUI look** to pick one:

- **SURVEYOR** (default): Gambler touches nothing; Surveyor's own look runs.
- **GAMBLER**: green felt, gold trim, poker chips and cards, plus token piles on the money box.
- **DOPAMINE**: rainbow ring, chasing lights, sparkles, bouncing charms.

While Gambler or Dopamine is selected it paints Surveyor's HUD boxes and the scoreboard sidebar, and the shaft wheel replaces Surveyor's on-screen entry title. Surveyor's Looks settings still apply: Colour, Opacity, HUD boxes and Scoreboard. The look setting is `surveyorLook` in `config/surveyor-addon.properties`.

**Shaft wheel look** follows the selected look (Gambler look = casino wheel, otherwise the rainbow wheel); force `GAMBLER` or `DOPAMINE` to override that. The standalone wheel (used without Surveyor) uses the rainbow style unless set to `GAMBLER`.

If a Surveyor update moves one of the hooked methods, the injectors are not required: the override quietly stops applying and Surveyor keeps its own look. If Gambler's painting ever throws, it logs one warning and hands control back to Surveyor until the game restarts.

## Build

Build with `gradlew build`. The Surveyor jar at `../Surveyor/build/libs/skysurveyor-${surveyor_version}.jar` (`0.30.0-beta.3`) is needed to compile the optional integration; it is not required to run Gambler.

## License

See [LICENSE](LICENSE).
