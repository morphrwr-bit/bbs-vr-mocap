# BBS VR Mocap (Fabric 1.20.1)

Client-side VR motion capture add-on for BBS FS. Target versions:

- Minecraft Java 1.20.1
- Fabric Loader 0.16.14+
- Fabric API 0.92.1+1.20.1
- BBS FS 2.7-1.20.1
- Vivecraft 1.20.1-1.3.15-fabric
- Java 17 or newer (the mod bytecode targets Java 17)

## Build on Windows

1. Install a JDK (Java 17 or newer) and make sure `java -version` works in Command Prompt.
2. Extract this project folder.
3. Double-click `build.bat`, or open Command Prompt in this folder and run `gradlew.bat build`.
4. After a successful build, the mod JAR will be at `build\libs\bbs-vr-mocap-0.1.0.jar`.

Gradle downloads its build tools and dependencies automatically, so the first build requires an internet connection. This project now fetches BBS FS and Vivecraft from their Modrinth Maven artifacts; you do not need to clone or separately build BBS FS.

## Install

Put the resulting JAR in the Fabric 1.20.1 `mods` folder together with:

- BBS FS 2.7 for Minecraft 1.20.1
- Fabric API for Minecraft 1.20.1
- Vivecraft 1.20.1-1.3.15 for Fabric

This add-on is client-only.

## Use

1. In BBS, open a film and add a replay with the default player model (`player/steve_3d` or `alex_3d`).
2. Select the replay and press **Arm VR recording** in its properties panel. Recording starts at the current cursor tick.
3. Close the editor and enter Vivecraft VR. Bind a controller button to **Start / stop VR recording** (F8 on keyboard by default).
4. Press once to start and again to stop. Position, yaw/pitch, head/body yaw, and both arm bones are written as keyframes.
5. Reopen the editor to preview the replay.

## Troubleshooting

- If Gradle cannot download dependencies, check the internet connection and try `gradlew.bat build` again.
- If the build reports a Java version problem, use JDK 17 or newer.
- If the game reports a missing dependency, verify that BBS FS, Fabric API, and Vivecraft versions match the list above.
