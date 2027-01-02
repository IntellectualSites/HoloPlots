# HoloPlots
[![Join us on Discord](https://img.shields.io/discord/268444645527126017.svg?label=&logo=discord&logoColor=ffffff&color=7389D8&labelColor=6A7EC2)](https://discord.gg/intellectualsites)
[![bStats Servers](https://img.shields.io/bstats/servers/6402)](https://bstats.org/plugin/bukkit/HoloPlots/6402)

## What is HoloPlots?

HoloPlots is an official PlotSquared addon that shows a hologram at the sign location of every claimed plot. If configured, the head of the plot owner floats above it.

![A plot hologram with the owner's head above it](https://i.imgur.com/g9wr5Vi.png)

## Downloads

Releases are available on [Modrinth](https://modrinth.com/plugin/holoplots).

## Requirements

- A Paper or Spigot server on 1.20.1, 1.20.2, 1.21.11, or 26.1.2 and newer
- [PlotSquared](https://www.spigotmc.org/resources/77506/) 7.1.0 or newer
- One of the following hologram plugins. If several are installed, the first one in this list is used.
  - [DecentHolograms](https://modrinth.com/plugin/decentholograms) 2.0.3 or newer
  - [FancyHolograms](https://modrinth.com/plugin/fancyholograms) 2.2.0 or newer, requires Paper. The 3.x snapshots are not supported yet.
  - [CMI](https://www.zrips.net/cmi/) 9.8.6.4 or newer, requires its hologram module to be enabled

HolographicDisplays is no longer supported.

## Configuration

By default, the holograms show the same text as the plot signs. You can change this in `plugins/HoloPlots/settings.yml`:

| Option | Description | Default |
|---|---|---|
| `spawn-player-head` | Show the head of the plot owner above the hologram | `true` |
| `use-resolvable-player-profiles` | Let the client load the head texture instead of the server, requires Paper 1.21.7 or newer | `true` |
| `lines` | The lines of the hologram, either keys from the PlotSquared message file or MiniMessage text. Supports `<id>` and `<owner>`. | The plot sign text |
| `offset` | Height of the hologram above the sign location, in blocks | `3` |
| `skull-server-owned` | Head shown on server plots, as a Base64 texture value or texture URL | None |
| `skull-everyone-owned` | Head shown on plots owned by everyone (`*`), as a Base64 texture value or texture URL | None |

If you only want holograms, disable the plot signs by setting `plot.create_signs` to `false` for your plot world in the PlotSquared `worlds.yml`.

## Support

If you have any questions or need help with something, please join our Discord server:

[![Join us on Discord](https://discordapp.com/api/guilds/268444645527126017/widget.png?style=banner2)](https://discord.gg/intellectualsites)

## Contributing

Found a bug or want to suggest a feature? Open an issue on the [issue tracker](https://github.com/IntellectualSites/HoloPlots/issues). Pull requests are welcome.

Building HoloPlots requires Java 21. Run `./gradlew build`, the plugin is then located in `build/libs`.
