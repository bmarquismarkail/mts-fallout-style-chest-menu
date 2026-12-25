# MTS: Fallout-Style Chest Menu 1.4.0

By Marquis the Sage. The internal ID stays `playtime_quickloot` for existing installations.

Build with a JDK 21, Bash and the libraries directory of a prepared Minecraft 1.21.1 / NeoForge 21.1.268 Prism runtime. This should contain the mapped NeoForge client JAR. Set JAVA_HOME if the JDK is outside /usr/lib/jvm/java-21-openjdk.

Create a libs directory beside build.sh and put these two Modrinth files in it for compilation.

- [lootr-neoforge-1.21.1-1.11.38.127.jar](https://modrinth.com/mod/lootr/version/SPOrIzX8)
- [travelersbackpack-neoforge-1.21.1-10.1.42.jar](https://modrinth.com/mod/rlloIFEV/version/5LyI0fiz)

Run `bash build.sh /path/to/PrismLauncher/libraries`. Only the mod’s classes and resources enter the final JAR. Both external mods are optional at runtime.

BackpackAccess looks up the block item capability on the targeted side. Server-side checks still use the backpack type, settings and active user APIs. A simulated extract supplies the preview, so slots with extraction disabled are hidden. Transfers simulate destination capacity, extract only that quantity, and insert the actual result. If capacity unexpectedly changes, the handler tries to restore the remainder to its slot before dropping any residual items at the player.

LootrAccess retains the player-specific inventory and provider-open calls. The overlay only operates with an integrated single-player server.
