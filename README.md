<img src=".github/assets/icon.png" width="96">

# RequiredMods

Control which mods your players should have!

## Features

- Easily allow, deny or require a set of mods on your server
- Show message to players if they are missing mods, or have denied ones
- Specify a shared client-server modpack version and notify players with outdated packs
- Commands to see players and their mods

## Installation

1. Download the latest jar file
2. Install RequiredMods to your server and clients

RequiredMods on the server by default will check if clients have RequiredMods installed as well as match versions of mods shared between the client and the server. This can be configured with the options below.

## Configuration

The server configuration file can be found in `config/requiredmods.json`. The client does not have any configuration.

- **enabled** (boolean): Whether to enable the mod
- **mode** (ALLOW | DENY | STRICT): Check below for explanation
- **allowMods** (string[]): List of mods to check for in "ALLOW" mode
- **denyMods** (string[]): List of mods to check for in "DENY" mode
- **requiredMods** (string[]): List of mods to check for in "STRICT" mode
- **allowExtraMods** (boolean): Whether to allow players to have extra mods differing from the `requiredMods` list when in STRICT mode. When this is off, mods in `allowMods` are still allowed
- **allowIncorrectMods** (boolean): Whether to allow players to join even if they have incorrect mods (only recommended for testing)
- **kickWithoutMod** (boolean): Whether to kick players who does not have RequiredMods installed
- **matchServerVersions** (boolean): Whether mods that both the server and the player have must be the exact same version as on the server. Server-only mods are skipped, and mods the player is missing are left to the modes above
- **ignoreVersionMods** (string[]): List of mods to skip in the version check
- **packVersion** (string): The latest modpack version. Players whose modpack ships a different version in `config/requiredmods-pack.txt` get a chat message asking them to update, but are not kicked. Leave empty to turn this off

Entries in `allowMods`, `denyMods` and `requiredMods` can include a version, like `"sodium@0.6.0"`, to only match that exact version. Without one, any version matches. A version set in a list the current mode checks takes priority over `matchServerVersions` for that mod.

Only top-level mods are checked. Mods bundled inside other mods (like the Fabric API modules) and built-ins like `minecraft` and `fabricloader` are skipped, and `fabric-api` and `requiredmods` themselves are always allowed.

### Modes

RequiredMods can work in a couple different ways:

- `ALLOW` mode: Uses the `allowMods` list to specify what mods players are allowed to have. Any mods outside this list will result in a failed check. Having less mods than the list is allowed.
- `DENY` mode: Uses the `denyMods` list to specify what mods players are not allowed to have. Using any mods in this list will result in a failed check.
- `STRICT` mode (default): Uses the `requiredMods` list to specify what mods players must have installed. Not having all the mods in this list will result in a failed check. You can allow players to have any extra mods in their modpack with `allowExtraMods`, or turn it off and list the optional mods they may have in `allowMods`
