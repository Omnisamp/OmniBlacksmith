package com.salyvn.omniblacksmith.config

import org.bukkit.Material
import org.bukkit.plugin.java.JavaPlugin
import java.util.Locale

data class ForgeOdds(
    val level: Int,
    val success: Double,
    val downgrade: Double,
    val destroy: Double
)

data class GemDefinition(
    val id: String,
    val displayName: String,
    val color: String,
    val material: Material,
    val attributeName: String,
    val statLabel: String,
    val baseBonus: Double,
    val perTierBonus: Double
) {
    fun bonusForTier(tier: Int): Double = baseBonus + perTierBonus * (tier.coerceAtLeast(1) - 1)
}

data class IdentifyRarity(
    val id: String,
    val weight: Int,
    val display: String,
    val color: String,
    val statMin: Double,
    val statMax: Double,
    val prefixes: List<String>
)

data class SetPieceSpec(
    val material: Material,
    val name: String
)

data class SetTierBonus(
    val description: String,
    val maxHealth: Double,
    val attackDamage: Double,
    val armor: Double,
    val movementSpeed: Double,
    val potionName: String,
    val potionAmplifier: Int
)

data class ArmorSetDefinition(
    val id: String,
    val displayName: String,
    val color: String,
    val icon: Material,
    val pieces: List<SetPieceSpec>,
    val twoPiece: SetTierBonus,
    val fourPiece: SetTierBonus
)

data class GuiButtonSpec(
    val slot: Int,
    val material: Material,
    val name: String,
    val lore: List<String>
)

data class ModuleButtonSpec(
    val slot: Int,
    val enabledMaterial: Material,
    val disabledMaterial: Material,
    val name: String,
    val lore: List<String>
)

class BlacksmithConfig(private val plugin: JavaPlugin) {

    @Volatile var starForgeEnabled: Boolean = true; private set
    @Volatile var gemSocketsEnabled: Boolean = true; private set
    @Volatile var gemFusionEnabled: Boolean = true; private set
    @Volatile var itemIdentifyEnabled: Boolean = true; private set
    @Volatile var setBonusesEnabled: Boolean = true; private set
    @Volatile var soulbindEnabled: Boolean = true; private set

    var updateCheckerEnabled: Boolean = true; private set
    var notifyOpsOnJoin: Boolean = true; private set
    var modrinthSlug: String = "omniblacksmith"; private set
    var spigotResourceId: Int = 0; private set

    var forgeMaxLevel: Int = 15; private set
    var forgeAttackPerLevel: Double = 0.75; private set
    var forgeArmorPerLevel: Double = 0.45; private set
    var forgeLoreLine: String = "&6Star-Force: &e+%level% &7(Bonus: +%bonus%)"; private set
    var forgeSuccessSound: String = "block.anvil.use"; private set
    var forgeFailSound: String = "entity.item.break"; private set
    var forgeDestroySound: String = "entity.generic.explode"; private set
    var protectionScrollMaterial: Material = Material.ENCHANTED_BOOK; private set
    var protectionScrollName: String = "&bProtection Scroll"; private set
    var protectionScrollLore: List<String> = emptyList(); private set
    var forgeOdds: Map<Int, ForgeOdds> = emptyMap(); private set

    var maxSockets: Int = 3; private set
    var maxGemTier: Int = 5; private set
    var fusionSuccessBase: Double = 0.85; private set
    var fusionSuccessDecay: Double = 0.12; private set
    var socketSound: String = "block.amethyst_block.chime"; private set
    var fusionSound: String = "block.enchantment_table.use"; private set
    var gemFailSound: String = "entity.villager.no"; private set
    var socketHeaderLore: String = "&dGem Sockets (%used%/%max%):"; private set
    var socketEntryLore: String = " &7- %color%%gem% Tier %tier% &8(+%bonus% %stat%)"; private set
    var gemItemLore: List<String> = emptyList(); private set
    var gems: Map<String, GemDefinition> = emptyMap(); private set

    var appraiseSound: String = "entity.player.levelup"; private set
    var unidentifiedMaterial: Material = Material.BOOK; private set
    var unidentifiedName: String = "&7Unidentified Relic Gear"; private set
    var unidentifiedLore: List<String> = emptyList(); private set
    var rarityLoreLine: String = "&7Appraised Rarity: %color%%rarity% &8(+%bonus% %stat%)"; private set
    var identifyBaseMaterials: List<Material> = emptyList(); private set
    var identifyRarities: List<IdentifyRarity> = emptyList(); private set

    var setRefreshTicks: Long = 40L; private set
    var setLoreLine: String = "&6Set Piece: %color%%set%"; private set
    var armorSets: Map<String, ArmorSetDefinition> = emptyMap(); private set

    var soulbindKeepOnDeath: Boolean = true; private set
    var soulbindBlockOtherPickup: Boolean = true; private set
    var soulbindBlockOtherUse: Boolean = true; private set
    var soulbindLoreLine: String = "&3Soulbound to: &b%owner%"; private set
    var soulbindSound: String = "block.beacon.activate"; private set

    var fillerMaterial: Material = Material.GRAY_STAINED_GLASS_PANE; private set
    var accentMaterial: Material = Material.BLACK_STAINED_GLASS_PANE; private set
    var stateEnabledText: String = "&aENABLED"; private set
    var stateDisabledText: String = "&cDISABLED"; private set

    var hubTitle: String = "&8OmniBlacksmith - Artisan Hub"; private set
    var hubSize: Int = 27; private set
    var hubButtons: Map<String, GuiButtonSpec> = emptyMap(); private set

    var forgeGuiTitle: String = "&8Star-Force Forge"; private set
    var forgeGuiSize: Int = 27; private set
    var forgeGearSlot: Int = 11; private set
    var forgeScrollSlot: Int = 13; private set
    var forgeActionSlot: Int = 15; private set
    var forgeBackSlot: Int = 22; private set
    var forgeActionButton: GuiButtonSpec = GuiButtonSpec(15, Material.ANVIL, "&6Enhance Placed Gear", emptyList()); private set
    var forgeBackMaterial: Material = Material.ARROW; private set
    var forgeBackName: String = "&7Back to Artisan Hub"; private set

    var gemGuiTitle: String = "&8Gem Socket and Fusion"; private set
    var gemGuiSize: Int = 27; private set
    var gemLeftSlot: Int = 10; private set
    var gemRightSlot: Int = 12; private set
    var gemSocketSlot: Int = 14; private set
    var gemFuseSlot: Int = 16; private set
    var gemBackSlot: Int = 22; private set
    var gemSocketButton: GuiButtonSpec = GuiButtonSpec(14, Material.SMITHING_TABLE, "&dSocket Gem into Gear", emptyList()); private set
    var gemFuseButton: GuiButtonSpec = GuiButtonSpec(16, Material.EXPERIENCE_BOTTLE, "&bFuse Two Identical Gems", emptyList()); private set
    var gemBackMaterial: Material = Material.ARROW; private set
    var gemBackName: String = "&7Back to Artisan Hub"; private set

    var identifyGuiTitle: String = "&8Item Appraisal Station"; private set
    var identifyGuiSize: Int = 27; private set
    var identifyInputSlot: Int = 11; private set
    var identifyActionSlot: Int = 15; private set
    var identifyBackSlot: Int = 22; private set
    var identifyActionButton: GuiButtonSpec = GuiButtonSpec(15, Material.SPYGLASS, "&bAppraise Relic", emptyList()); private set
    var identifyBackMaterial: Material = Material.ARROW; private set
    var identifyBackName: String = "&7Back to Artisan Hub"; private set

    var setGuiTitle: String = "&8Set Bonus Inspector"; private set
    var setGuiSize: Int = 27; private set
    var setGuiSlots: List<Int> = listOf(11, 15); private set
    var setBackSlot: Int = 22; private set
    var setBackMaterial: Material = Material.ARROW; private set
    var setBackName: String = "&7Back to Artisan Hub"; private set

    var soulbindGuiTitle: String = "&8Soulbind Altar"; private set
    var soulbindGuiSize: Int = 27; private set
    var soulbindInputSlot: Int = 11; private set
    var soulbindActionSlot: Int = 15; private set
    var soulbindBackSlot: Int = 22; private set
    var soulbindActionButton: GuiButtonSpec = GuiButtonSpec(15, Material.SOUL_LANTERN, "&3Soulbind Item", emptyList()); private set
    var soulbindBackMaterial: Material = Material.ARROW; private set
    var soulbindBackName: String = "&7Back to Artisan Hub"; private set

    var adminTitle: String = "&8OmniBlacksmith - Admin Panel"; private set
    var adminSize: Int = 36; private set
    var adminModuleButtons: Map<String, ModuleButtonSpec> = emptyMap(); private set
    var adminDemoUnidentified: GuiButtonSpec = GuiButtonSpec(20, Material.BOOK, "&bGive Demo Unidentified Blade", emptyList()); private set
    var adminDemoGems: GuiButtonSpec = GuiButtonSpec(21, Material.RED_DYE, "&dGive Demo Gems", emptyList()); private set
    var adminDemoScroll: GuiButtonSpec = GuiButtonSpec(22, Material.ENCHANTED_BOOK, "&9Give Protection Scroll", emptyList()); private set
    var adminDemoSet: GuiButtonSpec = GuiButtonSpec(23, Material.NETHERITE_CHESTPLATE, "&6Give Sunforged Set", emptyList()); private set
    var adminReloadButton: GuiButtonSpec = GuiButtonSpec(25, Material.LIME_CONCRETE, "&aReload Configuration", emptyList()); private set
    var adminBackButton: GuiButtonSpec = GuiButtonSpec(31, Material.ARROW, "&7Back to Artisan Hub", emptyList()); private set

    private var messages: Map<String, String> = emptyMap()

    fun load() {
        plugin.reloadConfig()
        val cfg = plugin.config

        starForgeEnabled = cfg.getBoolean("modules.star-forge", true)
        gemSocketsEnabled = cfg.getBoolean("modules.gem-sockets", true)
        gemFusionEnabled = cfg.getBoolean("modules.gem-fusion", true)
        itemIdentifyEnabled = cfg.getBoolean("modules.item-identify", true)
        setBonusesEnabled = cfg.getBoolean("modules.set-bonuses", true)
        soulbindEnabled = cfg.getBoolean("modules.soulbind", true)

        updateCheckerEnabled = cfg.getBoolean("update-checker.enabled", true)
        notifyOpsOnJoin = cfg.getBoolean("update-checker.notify-ops-on-join", true)
        modrinthSlug = cfg.getString("update-checker.modrinth-slug", "omniblacksmith") ?: "omniblacksmith"
        spigotResourceId = cfg.getInt("update-checker.spigot-resource-id", 0)

        forgeMaxLevel = cfg.getInt("star-forge.max-level", 15).coerceIn(1, 30)
        forgeAttackPerLevel = cfg.getDouble("star-forge.attack-per-level", 0.75)
        forgeArmorPerLevel = cfg.getDouble("star-forge.armor-per-level", 0.45)
        forgeLoreLine = cfg.getString("star-forge.lore-line", "&6Star-Force: &e+%level% &7(Bonus: +%bonus%)")!!
        forgeSuccessSound = cfg.getString("star-forge.success-sound", "block.anvil.use")!!
        forgeFailSound = cfg.getString("star-forge.fail-sound", "entity.item.break")!!
        forgeDestroySound = cfg.getString("star-forge.destroy-sound", "entity.generic.explode")!!
        protectionScrollMaterial = parseMaterial(cfg.getString("star-forge.protection-scroll.material"), Material.ENCHANTED_BOOK)
        protectionScrollName = cfg.getString("star-forge.protection-scroll.name", "&bProtection Scroll")!!
        protectionScrollLore = cfg.getStringList("star-forge.protection-scroll.lore")

        val oddsMap = LinkedHashMap<Int, ForgeOdds>()
        val oddsSec = cfg.getConfigurationSection("star-forge.odds")
        if (oddsSec != null) {
            for (key in oddsSec.getKeys(false)) {
                val lvl = key.toIntOrNull() ?: continue
                oddsMap[lvl] = ForgeOdds(
                    level = lvl,
                    success = oddsSec.getDouble("$key.success", 0.5).coerceIn(0.0, 1.0),
                    downgrade = oddsSec.getDouble("$key.downgrade", 0.0).coerceIn(0.0, 1.0),
                    destroy = oddsSec.getDouble("$key.destroy", 0.0).coerceIn(0.0, 1.0)
                )
            }
        }
        forgeOdds = oddsMap

        maxSockets = cfg.getInt("gem-sockets.max-sockets", 3).coerceIn(1, 8)
        maxGemTier = cfg.getInt("gem-sockets.max-gem-tier", 5).coerceIn(1, 10)
        fusionSuccessBase = cfg.getDouble("gem-sockets.fusion-success-base", 0.85).coerceIn(0.05, 1.0)
        fusionSuccessDecay = cfg.getDouble("gem-sockets.fusion-success-decay", 0.12).coerceIn(0.0, 0.5)
        socketSound = cfg.getString("gem-sockets.socket-sound", "block.amethyst_block.chime")!!
        fusionSound = cfg.getString("gem-sockets.fusion-sound", "block.enchantment_table.use")!!
        gemFailSound = cfg.getString("gem-sockets.fail-sound", "entity.villager.no")!!
        socketHeaderLore = cfg.getString("gem-sockets.socket-header-lore", "&dGem Sockets (%used%/%max%):")!!
        socketEntryLore = cfg.getString("gem-sockets.socket-entry-lore", " &7- %color%%gem% Tier %tier% &8(+%bonus% %stat%)")!!
        gemItemLore = cfg.getStringList("gem-sockets.gem-lore")

        val gemMap = LinkedHashMap<String, GemDefinition>()
        val gemSec = cfg.getConfigurationSection("gem-sockets.gems")
        if (gemSec != null) {
            for (rawId in gemSec.getKeys(false)) {
                val id = rawId.uppercase(Locale.ROOT)
                gemMap[id] = GemDefinition(
                    id = id,
                    displayName = gemSec.getString("$rawId.display-name", id)!!,
                    color = gemSec.getString("$rawId.color", "&f")!!,
                    material = parseMaterial(gemSec.getString("$rawId.material"), Material.EMERALD),
                    attributeName = gemSec.getString("$rawId.attribute", "ATTACK_DAMAGE")!!,
                    statLabel = gemSec.getString("$rawId.stat-label", "Bonus")!!,
                    baseBonus = gemSec.getDouble("$rawId.base-bonus", 1.0),
                    perTierBonus = gemSec.getDouble("$rawId.per-tier-bonus", 0.5)
                )
            }
        }
        gems = gemMap

        appraiseSound = cfg.getString("item-identify.appraise-sound", "entity.player.levelup")!!
        unidentifiedMaterial = parseMaterial(cfg.getString("item-identify.unidentified-item.material"), Material.BOOK)
        unidentifiedName = cfg.getString("item-identify.unidentified-item.name", "&7Unidentified Relic Gear")!!
        unidentifiedLore = cfg.getStringList("item-identify.unidentified-item.lore")
        rarityLoreLine = cfg.getString("item-identify.rarity-lore-line", "&7Appraised Rarity: %color%%rarity% &8(+%bonus% %stat%)")!!
        identifyBaseMaterials = cfg.getStringList("item-identify.base-materials")
            .map { parseMaterial(it, Material.DIAMOND_SWORD) }
            .ifEmpty { listOf(Material.DIAMOND_SWORD) }

        val rarityList = mutableListOf<IdentifyRarity>()
        val raritySec = cfg.getConfigurationSection("item-identify.rarities")
        if (raritySec != null) {
            for (rawId in raritySec.getKeys(false)) {
                val id = rawId.uppercase(Locale.ROOT)
                rarityList.add(
                    IdentifyRarity(
                        id = id,
                        weight = raritySec.getInt("$rawId.weight", 10).coerceAtLeast(1),
                        display = raritySec.getString("$rawId.display", id)!!,
                        color = raritySec.getString("$rawId.color", "&f")!!,
                        statMin = raritySec.getDouble("$rawId.stat-min", 1.0),
                        statMax = raritySec.getDouble("$rawId.stat-max", 2.0),
                        prefixes = raritySec.getStringList("$rawId.prefixes").ifEmpty { listOf("Appraised") }
                    )
                )
            }
        }
        identifyRarities = rarityList

        setRefreshTicks = cfg.getLong("set-bonuses.refresh-interval-ticks", 40L).coerceAtLeast(10L)
        setLoreLine = cfg.getString("set-bonuses.lore-line", "&6Set Piece: %color%%set%")!!
        val setMap = LinkedHashMap<String, ArmorSetDefinition>()
        val setsSec = cfg.getConfigurationSection("set-bonuses.sets")
        if (setsSec != null) {
            for (rawId in setsSec.getKeys(false)) {
                val id = rawId.lowercase(Locale.ROOT)
                val pieceMaps = setsSec.getMapList("$rawId.pieces")
                val pieces = pieceMaps.map { entry ->
                    SetPieceSpec(
                        material = parseMaterial(entry["material"]?.toString(), Material.NETHERITE_CHESTPLATE),
                        name = entry["name"]?.toString() ?: rawId
                    )
                }
                setMap[id] = ArmorSetDefinition(
                    id = id,
                    displayName = setsSec.getString("$rawId.display-name", rawId)!!,
                    color = setsSec.getString("$rawId.color", "&6")!!,
                    icon = parseMaterial(setsSec.getString("$rawId.icon"), Material.NETHERITE_CHESTPLATE),
                    pieces = pieces,
                    twoPiece = readTierBonus(cfg, "set-bonuses.sets.$rawId.two-piece"),
                    fourPiece = readTierBonus(cfg, "set-bonuses.sets.$rawId.four-piece")
                )
            }
        }
        armorSets = setMap

        soulbindKeepOnDeath = cfg.getBoolean("soulbind.keep-on-death", true)
        soulbindBlockOtherPickup = cfg.getBoolean("soulbind.block-other-pickup", true)
        soulbindBlockOtherUse = cfg.getBoolean("soulbind.block-other-use", true)
        soulbindLoreLine = cfg.getString("soulbind.lore-line", "&3Soulbound to: &b%owner%")!!
        soulbindSound = cfg.getString("soulbind.altar-sound", "block.beacon.activate")!!

        fillerMaterial = parseMaterial(cfg.getString("gui.filler-material"), Material.GRAY_STAINED_GLASS_PANE)
        accentMaterial = parseMaterial(cfg.getString("gui.accent-material"), Material.BLACK_STAINED_GLASS_PANE)
        stateEnabledText = cfg.getString("gui.state-enabled", "&aENABLED")!!
        stateDisabledText = cfg.getString("gui.state-disabled", "&cDISABLED")!!

        hubTitle = cfg.getString("gui.hub.title", "&8OmniBlacksmith - Artisan Hub")!!
        hubSize = normalizeSize(cfg.getInt("gui.hub.size", 27))
        val hButtons = LinkedHashMap<String, GuiButtonSpec>()
        val hSec = cfg.getConfigurationSection("gui.hub.buttons")
        if (hSec != null) {
            for (key in hSec.getKeys(false)) {
                hButtons[key] = readButton(cfg, "gui.hub.buttons.$key", 0, Material.ANVIL, key)
            }
        }
        hubButtons = hButtons

        forgeGuiTitle = cfg.getString("gui.forge-station.title", "&8Star-Force Forge")!!
        forgeGuiSize = normalizeSize(cfg.getInt("gui.forge-station.size", 27))
        forgeGearSlot = cfg.getInt("gui.forge-station.gear-slot", 11)
        forgeScrollSlot = cfg.getInt("gui.forge-station.scroll-slot", 13)
        forgeActionSlot = cfg.getInt("gui.forge-station.action-slot", 15)
        forgeBackSlot = cfg.getInt("gui.forge-station.back-slot", 22)
        forgeActionButton = GuiButtonSpec(
            slot = forgeActionSlot,
            material = parseMaterial(cfg.getString("gui.forge-station.action-material"), Material.ANVIL),
            name = cfg.getString("gui.forge-station.action-name", "&6Enhance Placed Gear")!!,
            lore = cfg.getStringList("gui.forge-station.action-lore")
        )
        forgeBackMaterial = parseMaterial(cfg.getString("gui.forge-station.back-material"), Material.ARROW)
        forgeBackName = cfg.getString("gui.forge-station.back-name", "&7Back to Artisan Hub")!!

        gemGuiTitle = cfg.getString("gui.gem-station.title", "&8Gem Socket and Fusion")!!
        gemGuiSize = normalizeSize(cfg.getInt("gui.gem-station.size", 27))
        gemLeftSlot = cfg.getInt("gui.gem-station.left-slot", 10)
        gemRightSlot = cfg.getInt("gui.gem-station.right-slot", 12)
        gemSocketSlot = cfg.getInt("gui.gem-station.socket-action-slot", 14)
        gemFuseSlot = cfg.getInt("gui.gem-station.fuse-action-slot", 16)
        gemBackSlot = cfg.getInt("gui.gem-station.back-slot", 22)
        gemSocketButton = GuiButtonSpec(
            slot = gemSocketSlot,
            material = parseMaterial(cfg.getString("gui.gem-station.socket-material"), Material.SMITHING_TABLE),
            name = cfg.getString("gui.gem-station.socket-name", "&dSocket Gem into Gear")!!,
            lore = cfg.getStringList("gui.gem-station.socket-lore")
        )
        gemFuseButton = GuiButtonSpec(
            slot = gemFuseSlot,
            material = parseMaterial(cfg.getString("gui.gem-station.fuse-material"), Material.EXPERIENCE_BOTTLE),
            name = cfg.getString("gui.gem-station.fuse-name", "&bFuse Two Identical Gems")!!,
            lore = cfg.getStringList("gui.gem-station.fuse-lore")
        )
        gemBackMaterial = parseMaterial(cfg.getString("gui.gem-station.back-material"), Material.ARROW)
        gemBackName = cfg.getString("gui.gem-station.back-name", "&7Back to Artisan Hub")!!

        identifyGuiTitle = cfg.getString("gui.identify-station.title", "&8Item Appraisal Station")!!
        identifyGuiSize = normalizeSize(cfg.getInt("gui.identify-station.size", 27))
        identifyInputSlot = cfg.getInt("gui.identify-station.input-slot", 11)
        identifyActionSlot = cfg.getInt("gui.identify-station.action-slot", 15)
        identifyBackSlot = cfg.getInt("gui.identify-station.back-slot", 22)
        identifyActionButton = GuiButtonSpec(
            slot = identifyActionSlot,
            material = parseMaterial(cfg.getString("gui.identify-station.action-material"), Material.SPYGLASS),
            name = cfg.getString("gui.identify-station.action-name", "&bAppraise Relic")!!,
            lore = cfg.getStringList("gui.identify-station.action-lore")
        )
        identifyBackMaterial = parseMaterial(cfg.getString("gui.identify-station.back-material"), Material.ARROW)
        identifyBackName = cfg.getString("gui.identify-station.back-name", "&7Back to Artisan Hub")!!

        setGuiTitle = cfg.getString("gui.set-inspector.title", "&8Set Bonus Inspector")!!
        setGuiSize = normalizeSize(cfg.getInt("gui.set-inspector.size", 27))
        setGuiSlots = cfg.getIntegerList("gui.set-inspector.set-slots").ifEmpty { listOf(11, 15) }
        setBackSlot = cfg.getInt("gui.set-inspector.back-slot", 22)
        setBackMaterial = parseMaterial(cfg.getString("gui.set-inspector.back-material"), Material.ARROW)
        setBackName = cfg.getString("gui.set-inspector.back-name", "&7Back to Artisan Hub")!!

        soulbindGuiTitle = cfg.getString("gui.soulbind-altar.title", "&8Soulbind Altar")!!
        soulbindGuiSize = normalizeSize(cfg.getInt("gui.soulbind-altar.size", 27))
        soulbindInputSlot = cfg.getInt("gui.soulbind-altar.input-slot", 11)
        soulbindActionSlot = cfg.getInt("gui.soulbind-altar.action-slot", 15)
        soulbindBackSlot = cfg.getInt("gui.soulbind-altar.back-slot", 22)
        soulbindActionButton = GuiButtonSpec(
            slot = soulbindActionSlot,
            material = parseMaterial(cfg.getString("gui.soulbind-altar.action-material"), Material.SOUL_LANTERN),
            name = cfg.getString("gui.soulbind-altar.action-name", "&3Soulbind Item")!!,
            lore = cfg.getStringList("gui.soulbind-altar.action-lore")
        )
        soulbindBackMaterial = parseMaterial(cfg.getString("gui.soulbind-altar.back-material"), Material.ARROW)
        soulbindBackName = cfg.getString("gui.soulbind-altar.back-name", "&7Back to Artisan Hub")!!

        adminTitle = cfg.getString("gui.admin.title", "&8OmniBlacksmith - Admin Panel")!!
        adminSize = normalizeSize(cfg.getInt("gui.admin.size", 36))
        val modButtons = LinkedHashMap<String, ModuleButtonSpec>()
        val modSec = cfg.getConfigurationSection("gui.admin.modules")
        if (modSec != null) {
            for (key in modSec.getKeys(false)) {
                modButtons[key] = ModuleButtonSpec(
                    slot = modSec.getInt("$key.slot", 10),
                    enabledMaterial = parseMaterial(modSec.getString("$key.enabled-material"), Material.LIME_DYE),
                    disabledMaterial = parseMaterial(modSec.getString("$key.disabled-material"), Material.GRAY_DYE),
                    name = modSec.getString("$key.name", key)!!,
                    lore = modSec.getStringList("$key.lore")
                )
            }
        }
        adminModuleButtons = modButtons
        adminDemoUnidentified = readButton(cfg, "gui.admin.demo-unidentified", 20, Material.BOOK, "&bGive Demo Unidentified Blade")
        adminDemoGems = readButton(cfg, "gui.admin.demo-gems", 21, Material.RED_DYE, "&dGive Demo Gems")
        adminDemoScroll = readButton(cfg, "gui.admin.demo-scroll", 22, Material.ENCHANTED_BOOK, "&9Give Protection Scroll")
        adminDemoSet = readButton(cfg, "gui.admin.demo-set", 23, Material.NETHERITE_CHESTPLATE, "&6Give Sunforged Set")
        adminReloadButton = readButton(cfg, "gui.admin.reload", 25, Material.LIME_CONCRETE, "&aReload Configuration")
        adminBackButton = readButton(cfg, "gui.admin.back", 31, Material.ARROW, "&7Back to Artisan Hub")

        val msgMap = LinkedHashMap<String, String>()
        val msgSec = cfg.getConfigurationSection("messages")
        if (msgSec != null) {
            for (key in msgSec.getKeys(false)) {
                msgMap[key] = msgSec.getString(key, "") ?: ""
            }
        }
        messages = msgMap
    }

    fun isModuleEnabled(moduleKey: String): Boolean = when (moduleKey.lowercase(Locale.ROOT)) {
        "star-forge" -> starForgeEnabled
        "gem-sockets" -> gemSocketsEnabled
        "gem-fusion" -> gemFusionEnabled
        "item-identify" -> itemIdentifyEnabled
        "set-bonuses" -> setBonusesEnabled
        "soulbind" -> soulbindEnabled
        else -> false
    }

    fun setModuleEnabled(moduleKey: String, enabled: Boolean) {
        val key = moduleKey.lowercase(Locale.ROOT)
        when (key) {
            "star-forge" -> starForgeEnabled = enabled
            "gem-sockets" -> gemSocketsEnabled = enabled
            "gem-fusion" -> gemFusionEnabled = enabled
            "item-identify" -> itemIdentifyEnabled = enabled
            "set-bonuses" -> setBonusesEnabled = enabled
            "soulbind" -> soulbindEnabled = enabled
            else -> return
        }
        plugin.config.set("modules.$key", enabled)
        plugin.saveConfig()
    }

    fun oddsFor(nextLevel: Int): ForgeOdds {
        return forgeOdds[nextLevel] ?: ForgeOdds(
            level = nextLevel,
            success = (1.0 - nextLevel * 0.06).coerceIn(0.10, 0.95),
            downgrade = if (nextLevel >= 5) 0.25 else 0.0,
            destroy = if (nextLevel >= 10) 0.08 else 0.0
        )
    }

    fun gem(id: String): GemDefinition? = gems[id.uppercase(Locale.ROOT)]

    fun armorSet(id: String): ArmorSetDefinition? = armorSets[id.lowercase(Locale.ROOT)]

    fun prefix(): String = messages["prefix"] ?: "&8[&6OmniBlacksmith&8] &r"

    fun message(key: String, fallback: String = ""): String = messages[key] ?: fallback

    fun parseMaterial(raw: String?, fallback: Material): Material {
        if (raw.isNullOrBlank()) return fallback
        return Material.matchMaterial(raw.trim().uppercase(Locale.ROOT)) ?: fallback
    }

    private fun normalizeSize(raw: Int): Int {
        val clamped = raw.coerceIn(9, 54)
        return ((clamped + 8) / 9) * 9
    }

    private fun readButton(
        cfg: org.bukkit.configuration.file.FileConfiguration,
        path: String,
        defaultSlot: Int,
        defaultMat: Material,
        defaultName: String
    ): GuiButtonSpec {
        return GuiButtonSpec(
            slot = cfg.getInt("$path.slot", defaultSlot),
            material = parseMaterial(cfg.getString("$path.material"), defaultMat),
            name = cfg.getString("$path.name", defaultName)!!,
            lore = cfg.getStringList("$path.lore")
        )
    }

    private fun readTierBonus(cfg: org.bukkit.configuration.file.FileConfiguration, path: String): SetTierBonus {
        return SetTierBonus(
            description = cfg.getString("$path.description", "") ?: "",
            maxHealth = cfg.getDouble("$path.max-health", 0.0),
            attackDamage = cfg.getDouble("$path.attack-damage", 0.0),
            armor = cfg.getDouble("$path.armor", 0.0),
            movementSpeed = cfg.getDouble("$path.movement-speed", 0.0),
            potionName = cfg.getString("$path.potion", "") ?: "",
            potionAmplifier = cfg.getInt("$path.potion-amplifier", 0)
        )
    }
}
