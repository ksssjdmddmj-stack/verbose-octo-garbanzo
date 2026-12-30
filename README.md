# Ultimates (Fabric, Minecraft 1.21.11)

**Status: untested.** This code has never been compiled or run.

## Build it (no software to install)

1. On a computer, unzip the download.
2. Create a new repository on github.com.
3. Choose "uploading an existing file" and drag in everything inside the
   `ultimates-mod` folder. Make sure the hidden `.github` folder goes too
   (Mac: Cmd+Shift+. shows it; Windows: View > Hidden items).
4. Open the **Actions** tab and wait for the `build` run.
5. Green: open the run and download `ultimates-jar`.
   Red: open the failed step, copy the lines starting with `error`, and send them to Claude.

## Play it

1. Install Fabric Loader for 1.21.11 from fabricmc.net.
2. Put Fabric API (for 1.21.11) and `ultimates-0.1.0.jar` (not the `-sources` one) in your `mods` folder.
3. Create a test world: Creative, cheats on. Use a throwaway world.

| Input | Action |
|---|---|
| `/ult village` | Build the village/forest test area and go there |
| `/ult cliff` | Build the cliff arena and go there |
| G | World Flip (aim with the mouse) |
| H | Storm Dragon (mouse steers the beam) |

Each ability has its own 15-second cooldown, and only one runs at a time.
Use Survival (`/gamemode survival`) to test the shield.

## Known limits

- Chests and other blocks with contents, fluids and bedrock are never picked up.
- Very large chunks are drawn with up to 1100 blocks, so small gaps can appear.
- If the game crashes mid-ability, the removed blocks are not restored.
