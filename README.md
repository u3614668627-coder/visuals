# VisualPlus

Client-side Fabric mod for **Minecraft 1.21.11**. Press **Right Shift** in game to open the menu
(change the key under Options > Controls).

- **Sky:** realistic day/night cycle with sun, moon, soft clouds, stars and Milky Way, plus Clear day, Pink dawn,
  Golden hour, Sunset, Blue hour, Starry night, Northern lights, Overcast, Storm and Custom colours
- **Crosshair:** 15 designs plus a pixel editor, outline, target highlight
- **Jump circles:** 12 shapes, two-colour gradient, size, speed, glow
- **Walk and hit particles:** 20 types with amount, spread, speed and colours
- **Ears:** 13 designs plus a pixel editor, size, position, shading, wiggle
- **Theme:** choose the menu colours

Every colour has a picker with hex input and a rainbow switch. Ears and effects are visible on your screen only.

## Get the jar

1. Open the **Actions** tab of this repository and open the newest **build** run.
2. Download **VisualPlus-jar** under *Artifacts* and unzip it.
3. Put `visualplus-2.0.0.jar` in `.minecraft/mods`, together with
   [Fabric API](https://modrinth.com/mod/fabric-api). You need Fabric Loader.

To build it yourself: `./gradlew build` (JDK 25), the jar lands in `build/libs/`.

Shader packs may override the custom sky. Turn vanilla clouds off (Options > Video Settings) so they do not
cover the new sky. The menu font is Poppins (SIL Open Font License, see `assets/visualplus/font/OFL.txt`).

## Add your own design

All designs are in `src/main/java/dev/visualplus/Designs.java`. Crosshairs and ears are pixel art in text:
add one line and it shows up in the menu.
