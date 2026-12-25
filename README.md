<img src="src/main/resources/icon.png" width="96" alt="Open chest with a green loot menu" align="right">

# MTS: Fallout-Style Chest Menu

By **Marquis the Sage**

Aim at a chest to see what’s inside. Scroll to the stack you want and press **F9** to take it, or press **F10** to take everything that fits. Items that don’t fit stay in the container.

**Local single-player only** · Minecraft Java 1.21.1 · NeoForge 21.1.268 or later in the 21.1 series · Java 21

## Controls

| Action | Default |
| --- | --- |
| Select a stack | Mouse wheel |
| Take the selected stack | F9 |
| Take all that fits | F10 |
| Open the regular container screen | Right-click |
| Let the hotbar or another mod use the wheel | Hold Alt while scrolling |

You can rebind both pickup keys under **Options → Controls → Key Binds → MTS:  Fallout-Style Chest Menu**.

## Finding unopened loot

Looking at a sealed chest won’t roll its loot. When the overlay prompts you, press **F9** to reveal the contents. Then select a stack or take everything that fits. The mod checks your reach and target again before moving items. Locked and obstructed chests still respect their access restrictions.

## Supported containers

- **Minecraft** — regular, trapped and double chests, barrels and shulker boxes.
- **Quark** — regular, trapped and double wood chests.
- **Lootr** — supported chests and barrels use your player or team inventory, including supported Quark chest variants.
- **Traveler’s Backpack** — place the backpack in the world to loot its main storage grid. Slots marked unsortable stay protected and are hidden from quick loot. Use the backpack interface for tools, upgrades, tanks and worn backpacks.

## Installation and compatibility

Place the JAR in your NeoForge profile’s `mods` folder and start a local single-player world. The mod uses Minecraft’s integrated server. It won’t provide quick looting on remote servers or Realms.

You can use vanilla containers without installing any of the integrations. **If you have either of the following mods installed, choose one of the versions listed below.** NeoForge can refuse to start with a different version.

| Optional mod | Compatible versions |
| --- | --- |
| Lootr | `1.21.1-1.11.38.127` or `1.21.1-1.11.38.128` |
| Traveler’s Backpack | `10.1.42` or `10.1.43` |

![A placed backpack with emeralds and lapis in the quick loot menu](docs/backpack.png)

## Development

See the [build instructions](BUILD.md), [changelog](CHANGELOG.md) and [MIT license](LICENSE.txt).
