# Surveyor Add-on

This Fabric client addon adds a custom HUD look, animated shaft-entry overlay, and a pile of juice for Pristine gemstone rewards in Surveyor.

## Pristine effects

Every `PRISTINE! You found <gem> xN!` chat line becomes a popup plus:

- **Combo counter**: procs within 10s of each other build an `xN COMBO!` that grows and reddens, then shatters when it expires.
- **Rising-pitch sounds**: each proc in a combo plays a pling one semitone higher; bigger procs add a chime or full fanfare.
- **Pop-in animation**: popups overshoot-scale in, shake on spawn, and the number counts up.
- **Rarity tiers**: by amount (and Flawless/Perfect grade). Higher tiers get gold glow, an outline, screen flash, particles, and rainbow text.
- **Screen flash and vignette**, plus a HUD shake on the biggest procs.
- **Particle burst** in the gem's color.
- **Toast feed** on the right edge with slot-style rolling names; same-gem procs stack.
- **Personal bests**: biggest proc, best combo, best coins/hour (session profit / session time, after 10 min). Saved to `config/surveyor-addon-records.properties`.
- **Milestone banners**: every 100 lifetime pristines, 1M session coins, then every 100M, with fireworks.

Press `O` in-game (or change the key under Controls) for popup settings. **More effects...** has a toggle for every effect above and test buttons. Settings are saved in `config/surveyor-addon.properties`.

Tier thresholds live in `PristineTier` and are guesses; tune them to your real proc sizes.

## Build

Build with `gradlew build`. The Surveyor mod JAR must be available at `../Surveyor/build/libs/skysurveyor-${surveyor_version}.jar`.

## License

See [LICENSE](LICENSE).
