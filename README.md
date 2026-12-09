# OmniBlacksmith

Modular Paper and Folia 1.21+ RPG gear progression suite combining six blacksmithing systems into a single plugin with zero external hard dependencies.

## Included Modules

1. **Star-Force Forge (`star-forge`)**: Upgrade weapons and armor from `+0` to `+15` with configurable success, downgrade, and destruction odds, Protection Scroll safeguards, real vanilla attribute scaling, and sound/particle feedback.
2. **Gem Sockets (`gem-sockets`)**: Socket five RPG gemstone types (`Ruby`, `Sapphire`, `Emerald`, `Topaz`, `Onyx`) into weapons and armor with persistent PDC attribute modifiers and dynamic lore lines.
3. **Gem Fusion (`gem-fusion`)**: Combine two identical Tier-N gemstones into a Tier-(N+1) gemstone up to Tier 5.
4. **Item Appraisal (`item-identify`)**: Right-click or station-appraise Unidentified Gear items into rolled rarity tiers (`Common` through `Mythic`) with random combat stat bonuses.
5. **Equipment Set Bonuses (`set-bonuses`)**: Track equipped pieces from configured armor and weapon sets (`Sunforged Vanguard`, `Shadowstalker`) and apply 2-piece and 4-piece passive attribute and potion bonuses on Folia-safe entity schedulers.
6. **Soulbind Protection (`soulbind`)**: Bind items to a player UUID with keep-on-death restoration, anti-pickup protection, and anti-use enforcement.

## Commands

- `/blacksmith` (aliases: `/bs`, `/omniblacksmith`, `/forge`): Open the Artisan Station Hub GUI.
- `/blacksmith forge`: Attempt Star-Force enhancement on your held item (uses Protection Scroll in inventory if present).
- `/blacksmith socket`: Open the Gem Socket and Fusion Station GUI.
- `/blacksmith fuse`: Open the Gem Socket and Fusion Station GUI.
- `/blacksmith identify`: Appraise the Unidentified Gear item in your main hand.
- `/blacksmith sets`: View active set bonuses in chat.
- `/blacksmith soulbind`: Soulbind the item in your main hand.
- `/blacksmith admin`: Open the Admin Control Panel GUI to toggle modules, mint demo items, and reload.
- `/blacksmith toggle <module>`: Toggle any module at runtime.
- `/blacksmith give <unidentified|ruby|sapphire|emerald|topaz|onyx|scroll|sunforged|shadowstalker>`: Grant demo items.
- `/blacksmith reload`: Reload `config.yml`.
- `/blacksmith version`: Display current and latest available version.

## Permissions

- `omniblacksmith.use` (default: `true`): Access player stations and commands.
- `omniblacksmith.admin` (default: `op`): Access admin panel, toggles, demo item grants, and reload.

## Placeholders (PlaceholderAPI)

- `%omniblacksmith_hand_stars%`: Star-Force level of the held item.
- `%omniblacksmith_hand_gems%`: Number of socketed gems on the held item.
- `%omniblacksmith_active_sets%`: Number of sets with at least 2 pieces equipped.
- `%omniblacksmith_module_<key>%`: Returns `enabled` or `disabled`.

## Compatibility

- Paper, Purpur, and Folia `1.21` - `1.21.8` (Java 21).
- Standalone on vanilla and PDC items; optionally reads and preserves MMOItems metadata and hooks PlaceholderAPI and Vault when present.

## Building

```bash
./gradlew test assemble --no-daemon
```
