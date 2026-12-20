# Changelog

## 0.1.5.12
- First-start tour: four short cards that follow the screens the app really has: welcome, the platform list, what to do inside a platform (L1 and R1, A, Y and X), and ready. With fewer than two platforms, or an empty library, the tour shows sample games on three demo platforms marked Demo, SNES (4), GBA (2) and PSX (1), so L1 and R1 can be tried. With an empty library the last card explains how to add games and offers to create the folders.
- Two one-time tips: "No artwork yet" (offers the Artwork settings) and "No emulator for a platform" (offers to install Cauldron or choose an emulator).
- Settings, Updates and info: "Replay the tour".

## 0.1.5.11
- Cauldron is now installed from its new repository, `robsretroroom/cauldron_emulator`.

## 0.1.5.10
First build signed with the permanent release key.
- **Uninstall the old Hearth once before installing** (back up first in Settings). Android refuses to update an app signed with a different key. Updates install normally from here on.
- New README, MIT license, changelog and issue templates.
- Cauldron downloads now come from `robsretroroom/Flint`.

## 0.1.5.9
- Favorites and hidden games are shared with Cauldron through `Documents/Hearth/hearth-shared.json` (format v1).
- "Create a Hearth folder" also creates `Roms/bios`.
- Cauldron integration: seamless Starting handover, Hearth's colours passed to Cauldron, Flint is migrated to Cauldron, installer picks `Cauldron-<version>.apk`.
- One vector star for favorites everywhere, centred in round buttons.
- Showcase hero is blurred at its original resolution, without pixelation.
- Platform tabs no longer lose the edge of the focus ring.

Earlier 0.1.x versions were development builds and are no longer published.
