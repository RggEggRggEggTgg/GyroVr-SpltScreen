# GyroVR Split Screen (Fabric 1.20.1)

A client-side Fabric mod that duplicates the final rendered game image into two side-by-side panels.

## Toggle
Press **V** to turn split-screen mode on or off. It is off by default.

## Important limitation
This is a side-by-side duplicated image, not true stereoscopic VR. Both halves show the same camera image, so it does not create binocular depth or separate left/right eye perspectives. It also does not add head/roll tracking.

## Build on GitHub
1. Open the repository's **Actions** tab.
2. Run **Build GyroVR Split Screen**, or push a commit to the main branch.
3. Open the completed workflow run and download the `gyrovr-splitscreen-1.20.1` artifact.
4. Extract the artifact ZIP; put the `.jar` in the Minecraft `mods` folder alongside Fabric API.

Minecraft 1.20.1, Fabric Loader, Fabric API, Java 17.
