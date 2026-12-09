# Chess PvP (Fabric mod for Minecraft 26.3)

Every player is a **chess piece**. Each piece has a passive, two abilities (keys) and a **perk for the weapon in your hand**. Reroll your piece with the craftable **Chaos Die**.

> **Important - read first:** this source was written without being able to download Minecraft or Fabric, so it has **never been compiled or played in the game**. The pure game logic (`src/main/java/com/chesspvp/core`) is unit-tested (4,746 checks pass) and all resources/language keys are checked (`tools/check_assets.py`). The Minecraft-facing code was checked against real Fabric 26.3 source code, but a small compile error is still possible. If the build prints an error, send it to me and it is usually a one-line fix.

## Build
1. Install **JDK 25**.
2. Linux/Mac: `./build.sh`   Windows: double-click `build.bat`   (or `./gradlew build`)
3. Take `build/libs/chess-pvp-1.0.0.jar` (not the `-sources` one) and put it in your `mods` folder together with **Fabric API**. Install the mod on the server **and** the clients (keybinds, HUD and dashes need the client part).

No JDK or internet at home? Upload the folder to GitHub: the included workflow (`.github/workflows/build.yml`) builds the jar for you (download it under *Actions -> Artifacts*).

**Other Minecraft version (e.g. 26.4):** change `minecraft_version`, `loader_version`, `fabric_api_version` in `gradle.properties` to the values on https://fabricmc.net/develop and the `"minecraft"` range in `src/main/resources/fabric.mod.json`.

## Keys (rebindable in Options -> Controls -> Chess PvP)
| Key | Action |
|---|---|
| R | Ability 1 |
| G | Ability 2 |
| V | Use a Chaos Die from your inventory (reroll piece) |
| B | Show your piece sheet in chat |

## Crafting
- **Chaos Die**: `I Q I / Q E Q / I Q I` (I = iron ingot, Q = nether quartz, E = ender pearl). Rolls a random new piece (never the same one). One die is used up.
- **Piece tokens** (pick the piece you want, shapeless): Pawn = 2 iron ingots; Knight = diamond + 2 leather + iron ingot; Bishop = diamond + book + gold ingot + lapis; Rook = diamond + 3 stone bricks + 2 iron ingots; Queen = 2 diamonds + gold block + ender pearl; King = nether star + gold block + 2 diamonds.
- Changing piece has a shared cooldown (default 20 s). Everything is in the *Chess PvP* creative tab.

## Pieces
| Piece | Passive | Ability 1 (R) | Ability 2 (G) |
|---|---|---|---|
| Pawn | Bonus damage vs stronger pieces (up to +2 hearts) | Advance - dash + Speed II | En Passant - next hit is avoided and countered |
| Knight | Jump Boost I | Knight's Leap - big jump + slow fall | Fork - hits the 2 nearest enemies in front |
| Bishop | Regeneration I out of combat | Diagonal Slide - dash on a diagonal | Sanctify - heals you + team 4 hearts, cleanses |
| Rook | Resistance I while sneaking | Fortress - Resistance III + Absorption, but slow | Rook Charge - straight-line charge, damage + shove |
| Queen | Speed I, but glowing | Queen's Charge - dash in look direction, damage | Dominion - shockwave around you |
| King | Resistance I | Royal Decree - buffs you + team | King's Step - short step + Resistance IV |

Teammates are players on the same **scoreboard team** (`/team add ...`); nobody is "allied" without teams.

## Weapon perks
28 perks, e.g. Queen + sword = *Royal Blade* (+1 heart damage, slows hit target), Rook + mace = *Wrecking Ball*, Bishop + sword = *Holy Blade* (lifesteal), Knight + spear = *Lance Charge*. Weapon types: sword, axe, spear, mace, trident, bow, crossbow, bare hands. Press **B** or use `/chess info` to see the exact numbers for your piece.

## Add-ons
- **Pawn promotion**: a pawn that captures 4 players is promoted to a random better piece.
- **Capture rewards**: killing a player gives Absorption hearts (more for stronger pieces); killing a **King** is announced as **CHECKMATE** and gives the biggest reward.
- **Underdog bonus** and **En Passant** counter for pawns.
- **HUD** with your piece, cooldown bars and the perk of the held weapon.
- **Commands** (op level): `/chess` (own info), `/chess list`, `/chess set <players> <piece>`, `/chess reroll <players>`, `/chess resetcooldowns <players>`, `/chess reload`.
- **Config** `config/chesspvp.json` (created on first start): first-join piece, reroll on death, reroll cooldown, cooldown/damage multipliers, promotion, rewards, queen glow, chat feedback, reroll weights.
- English and German translation. Piece data is saved per player and survives death/relog.

## Project layout
- `src/main/java/com/chesspvp/core` - pure Java rules (pieces, perks, cooldowns) - testable without Minecraft
- `src/main/java/com/chesspvp/mc` - server side (events, abilities, items, commands)
- `src/client/java/com/chesspvp/client` - keybinds, HUD, dash handling
- `logic-tests/run-logic-tests.sh` - runs the unit tests (needs only a JDK)
- `tools/check_assets.py` - checks language keys, models, textures, recipes

License: MIT.
