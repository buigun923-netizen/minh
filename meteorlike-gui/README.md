# MeteorLike GUI (Fabric, Minecraft 26.2)

Meteor-style ClickGUI: category windows (draggable), left-click = toggle, right-click = expand settings,
sliders/booleans, purple accent, HUD modules (Watermark, FPS, Coordinates, ModuleList).

- Open/close: Right Shift (rebind in Controls)
- Requires: JDK 25, Fabric Loader 0.19.x, Fabric API 0.154.0+26.2

## Build
1. Copy `gradlew`, `gradlew.bat` and `gradle/wrapper/` from https://github.com/FabricMC/fabric-example-mod
   into this folder (or run `gradle wrapper` if you have Gradle installed).
2. `./gradlew build`  ->  jar is in `build/libs/`
3. `./gradlew runClient` to test.

## Add a module
Edit `ModuleManager.init()`:
    Module m = add(new Module("MyModule", "Description", Category.MISC));
    m.bool("Option", true);
    m.num("Value", 5, 0, 10, 0.5);
Then check `m.enabled` wherever your logic runs (tick event, HUD, mixin...).

## Combat modules (singleplayer only)
They do nothing on multiplayer servers or LAN-opened worlds (`MaceFeatures.allowed()`).
- MaceSmash: fakes fall distance on the integrated server when you hit with a Mace while airborne.
- NoCooldown: attack strength is always full.
- Reach: adds to the ENTITY_INTERACTION_RANGE attribute.
- MaceSwap: finds a Mace in the hotbar on attack, swaps to it, swaps back next tick.
Not included: armor-piercing (needs a mixin on damage calculation).
