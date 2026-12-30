# Staff Element

A fresh Paper plugin project by Nathan. It adds a soulbound Mystic Trident and four elemental gems: Fire, Water, Air and Earth.

## Features in this starter build

- `/elements` opens an in-game guide with element, recipe, ability, level and repair information.
- Four craftable elemental gems. Each gem recipe uses four Mystic Dust plus two element-specific ingredients.
- Hold an elemental gem in your main hand and your Mystic Trident in your offhand, then right-click to attach it.
- Right-click with the trident for the primary ability; sneak + right-click for the secondary; double right-click for the ultimate.
- Environmental boosts: Fire in the Nether/near lava, Water in oceans/rivers/underwater, Air at high altitude/during thunderstorms, and Earth underground/in mountain biomes.
- Ability use and mob kills award staff XP. 100 XP advances a staff from Level 1 to 2 and from Level 2 to 3.
- On death, an elemental staff drops one level: 3 to 2, 2 to 1, and 1 to unpowered. The trident itself is returned to its owner on respawn.
- Level 2 and Level 1 repair items restore the staff to Level 3 and Level 2 respectively. Repair items only work with a gem attached and at the matching level.
- Other players cannot use or move a recognized soulbound trident through the inventory click event.

## Build

This project targets Java 25 and Paper API `26.4.1.build.+`.

1. Upload the contents of this folder to a new GitHub repository (make sure the `.github` folder is included).
2. Push to `main` or `master`, or manually run the **Build Staff Element** workflow under GitHub Actions.
3. Download the `StaffElement-plugin` artifact from the successful workflow run.
4. Put the JAR in the server's `plugins` folder and restart the Paper server.

## Notes

- This is a fresh starter implementation and has not been compiled against your exact server build in this environment. Let GitHub Actions validate the Paper dependency and API compatibility; if the build reports an error, share the Actions log and it can be corrected.
- Recipe ingredients and ability values are intentionally easy to tune in `StaffElementPlugin.java`.
