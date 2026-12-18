# GyroVR Split Screen (Fabric 1.20.1)

A client-side Fabric mod that displays the game in two side-by-side panels for a phone VR headset.

## Multi-view setting
Open **Options** in Minecraft and use the **Multi-view: ON/OFF** button near the bottom. The setting is saved in `config/gyrovr.json`.

You can also press **V** to toggle multi-view while playing.

## Important limitation
This version duplicates the same finished camera image into both panels. It is a split-screen presentation, not true stereoscopic VR: it does not render separate left/right camera perspectives or create binocular depth. It also does not add head/roll tracking.

## Build on GitHub
1. Open the repository's **Actions** tab.
2. Run **Build GyroVR Split Screen**, or push a commit to the main branch.
3. Open the completed workflow run and download the `gyrovr-splitscreen-1.20.1` artifact.
4. Extract the artifact ZIP; put the `.jar` in the Minecraft `mods` folder alongside Fabric API.

Minecraft 1.20.1, Fabric Loader, Fabric API, Java 17.
