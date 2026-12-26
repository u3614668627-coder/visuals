# VisualPlus

Client-side Fabric mod for **Minecraft 1.21.11**. Press **Right Shift** in game to open the menu
(change the key under Options > Controls).

| Feature | Designs |
|---|---|
| Sky (overworld) | Vanilla, Sunset, Cotton candy, Blood moon, Ocean, Galaxy, Midnight, Vaporwave, Toxic, Aurora, Rainbow |
| Crosshair | Vanilla + 13 designs, any colour, 3 sizes |
| Jump circles | Ring, Double ring, Disc, Glow, Dashed, Hexagon, Square, Star, Spiral |
| Walk and hit particles | Hearts, Flames, Soul flames, End rod, Cherry, Notes, Snow, Electric, Totem, Glow, Crit, Magic, Emerald, Witch, Cloud, Color dust |
| Ears | Cat, Bunny, Fox, Bear, Panda, Mouse, Dog, Elf, Devil horns, Antlers |

Ears and effects are visible on your screen only.

## Get the jar

1. Open the **Actions** tab of this repository and open the newest **build** run.
2. Download **VisualPlus-jar** under *Artifacts* and unzip it.
3. Put `visualplus-1.0.0.jar` in `.minecraft/mods`, together with
   [Fabric API](https://modrinth.com/mod/fabric-api). You need Fabric Loader.

To build it yourself: `./gradlew build` (JDK 25), the jar lands in `build/libs/`.

Shader packs may override the custom sky.

## Add your own design

All designs are in `src/main/java/dev/visualplus/Designs.java`. Crosshairs and ears are pixel art in text:
add one line and it shows up in the menu.
