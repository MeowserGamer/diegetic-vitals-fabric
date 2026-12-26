# Diegetic Vitals

A client-only Fabric mod for Minecraft 26.3. Health, freezing, fire, and hunger cues are drawn as subtle screen-edge effects; the mod does not change gameplay or send packets.

## Package structure

```text
src/
├── client/java/dev/meowser/diegeticvitals/client/
│   ├── DiegeticVitalsClient.java
│   ├── DiegeticHudRenderer.java
│   └── DiegeticConfig.java
└── main/resources/
    ├── fabric.mod.json
    └── diegetic-vitals.mixins.json
```

The empty client mixin configuration is included for projects that later need one. This implementation uses Fabric's HUD element registry to optionally replace the vanilla health and food elements, so it does not currently require a mixin.

The 26.3 HUD layer API uses `GuiGraphicsExtractor` and `HudElementRegistry`; older `HudRenderCallback` / `DrawContext` snippets target a different API. The renderer draws procedural edge gradients and preallocated embers, so it works without art files. Optional texture replacements can be placed at:

- `src/main/resources/assets/diegetic_vitals/textures/gui/vignette.png`
- `src/main/resources/assets/diegetic_vitals/textures/gui/frost_border.png`

Replace the procedural edge-gradient calls in `DiegeticHudRenderer` with textured quads if you add those assets.

## Client configuration

The mod creates `config/diegetic_vitals.json` on first launch. It supports:

```json
{
  "lowHealthEnabled": true,
  "heartbeatEnabled": true,
  "freezingEnabled": true,
  "fireEnabled": true,
  "hungerEnabled": true,
  "hideVanillaHealth": false,
  "hideVanillaHunger": false,
  "effectIntensity": 1.0,
  "heartbeatVolume": 0.18
}
```

`effectIntensity` is clamped to `0.0`–`1.5` and `heartbeatVolume` to `0.0`–`1.0`. The hide-bar options only suppress their matching vanilla bar while that diegetic effect is active.

Build with Gradle and a Java 25 JDK using `gradle build`.