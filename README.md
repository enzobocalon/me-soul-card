<img src="https://media.forgecdn.net/attachments/description/1445271/description_095107f6-62f4-4039-833e-93a7ae19a287.png" width="256" />

# **ME Soul Card**

An AE2 upgrade that allows you to accelerate your machines using Souls directly from your AE2 network, without the mess of Soul Surges.



### **Usage**

Craft the Soul Card and install it in a compatible AE2 machine (Pattern Providers, Interfaces, Export Buses, and Import Buses). **The upgrade is only compatible with the part variants of the corresponding machines.**


### **About the locks**

The mod features a system that prevents multiple AE2 machines from accelerating the same block, as well as combining AE2 acceleration with Soul Surges. This means tick acceleration cannot scale beyond what is achievable with Soul Surges.

You can disable this behaviour in configs.



### **Requirements**

Minecraft 26.1.2 with Java 25 and NeoForge 26.1.2.126 or later in the 26.1.2 series.

Tested dependencies include Applied Energistics 2 26.1.16-beta, GuideME 26.1.17-beta, Titanium 4.0.19, Industrial Foregoing 26.1.2-3.7.5, Industrial Foregoing Souls 1.10.7 and Soulplied Energistics 1.0.3 for 26.1.2.

### Development

- `./gradlew build` creates the mod in `build/libs`.
- `./gradlew -Psmoke runGameTestServer` checks the recipe, AE2 part integration, slot filtering, persistence, furnace ticks and acceleration lock in a test world.
- `./gradlew -Psmoke runClient` starts the client and closes it automatically after initial loading. Omit `-Psmoke` to play.
- Add `-Paddons` to either test command to load AdvancedAE, ExtendedAE, Applied Flux and their supporting libraries. ExpandedAE has no verified build for this target.



### **Credits**

[Applied Energistics 2](https://www.curseforge.com/minecraft/mc-mods/applied-energistics-2)

[Soulplied Energistics](https://www.curseforge.com/minecraft/mc-mods/soulplied-energistics)