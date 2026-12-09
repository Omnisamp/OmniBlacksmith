package com.salyvn.omniblacksmith.gem

import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.config.GemDefinition
import com.salyvn.omniblacksmith.util.GearUtil
import com.salyvn.omniblacksmith.util.TextUtil
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.util.Locale
import java.util.concurrent.ThreadLocalRandom

data class SocketedGem(
    val gemId: String,
    val tier: Int
)

data class GemIdentity(
    val definition: GemDefinition,
    val tier: Int
)

class GemSocketModule(
    private val plugin: JavaPlugin,
    private val config: BlacksmithConfig
) {

    val gemTypeKey = NamespacedKey(plugin, "gem_type")
    val gemTierKey = NamespacedKey(plugin, "gem_tier")
    val socketListKey = NamespacedKey(plugin, "socketed_gems")

    fun createGemItem(gemId: String, tier: Int, amount: Int = 1): ItemStack? {
        val def = config.gem(gemId) ?: return null
        val clampedTier = tier.coerceIn(1, config.maxGemTier)
        val item = ItemStack(def.material, amount.coerceAtLeast(1))
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent("${def.color}${def.displayName} Gemstone &7(Tier $clampedTier)"))
        val bonusText = GearUtil.formatDecimal(def.bonusForTier(clampedTier))
        val lore = config.gemItemLore.map { line ->
            line.replace("%tier%", clampedTier.toString())
                .replace("%max_tier%", config.maxGemTier.toString())
                .replace("%bonus%", bonusText)
                .replace("%stat%", def.statLabel)
        }
        if (lore.isNotEmpty()) meta.lore(TextUtil.guiLore(lore))
        meta.persistentDataContainer.set(gemTypeKey, PersistentDataType.STRING, def.id)
        meta.persistentDataContainer.set(gemTierKey, PersistentDataType.INTEGER, clampedTier)
        item.itemMeta = meta
        return item
    }

    fun readGem(item: ItemStack?): GemIdentity? {
        val meta = item?.itemMeta ?: return null
        val id = meta.persistentDataContainer.get(gemTypeKey, PersistentDataType.STRING) ?: return null
        val tier = meta.persistentDataContainer.get(gemTierKey, PersistentDataType.INTEGER) ?: return null
        val def = config.gem(id) ?: return null
        return GemIdentity(def, tier.coerceIn(1, config.maxGemTier))
    }

    fun socketedGems(item: ItemStack?): List<SocketedGem> {
        val meta = item?.itemMeta ?: return emptyList()
        val raw = meta.persistentDataContainer.get(socketListKey, PersistentDataType.STRING) ?: return emptyList()
        return parseSocketList(raw)
    }

    fun socketGem(player: Player, target: ItemStack, gemItem: ItemStack): Boolean {
        if (!config.gemSocketsEnabled) {
            sendMessage(player, "module-disabled", "%module%" to "gem-sockets")
            return false
        }
        if (!GearUtil.isEnhanceable(target)) {
            sendMessage(player, "gem-invalid-target")
            return false
        }
        val gem = readGem(gemItem)
        if (gem == null) {
            sendMessage(player, "gem-invalid-gem")
            return false
        }
        val current = socketedGems(target).toMutableList()
        if (current.size >= config.maxSockets) {
            sendMessage(player, "gem-sockets-full", "%max%" to config.maxSockets.toString())
            return false
        }

        current.add(SocketedGem(gem.definition.id, gem.tier))
        writeSocketsAndAttributes(target, current)
        GearUtil.playSound(player, config.socketSound, 1.0f, 1.2f)
        player.world.spawnParticle(Particle.END_ROD, player.location.clone().add(0.0, 1.2, 0.0), 14, 0.35, 0.35, 0.35, 0.03)
        sendMessage(
            player,
            "gem-socket-success",
            "%color%" to gem.definition.color,
            "%gem%" to gem.definition.displayName,
            "%tier%" to gem.tier.toString()
        )
        return true
    }

    fun fuseGems(player: Player, first: ItemStack?, second: ItemStack?): ItemStack? {
        if (!config.gemFusionEnabled) {
            sendMessage(player, "module-disabled", "%module%" to "gem-fusion")
            return null
        }
        val g1 = readGem(first)
        val g2 = readGem(second)
        if (g1 == null || g2 == null || g1.definition.id != g2.definition.id || g1.tier != g2.tier) {
            sendMessage(player, "gem-fuse-invalid")
            return null
        }
        if (g1.tier >= config.maxGemTier) {
            sendMessage(player, "gem-fuse-max", "%max%" to config.maxGemTier.toString())
            return null
        }

        val chance = fusionChance(g1.tier, config.fusionSuccessBase, config.fusionSuccessDecay)
        val succeeded = ThreadLocalRandom.current().nextDouble() < chance
        return if (succeeded) {
            val nextTier = g1.tier + 1
            val created = createGemItem(g1.definition.id, nextTier, 1)
            GearUtil.playSound(player, config.fusionSound, 1.0f, 1.15f)
            player.world.spawnParticle(Particle.WITCH, player.location.clone().add(0.0, 1.2, 0.0), 18, 0.4, 0.4, 0.4, 0.05)
            sendMessage(
                player,
                "gem-fuse-success",
                "%color%" to g1.definition.color,
                "%gem%" to g1.definition.displayName,
                "%tier%" to nextTier.toString()
            )
            created
        } else {
            GearUtil.playSound(player, config.gemFailSound, 1.0f, 0.9f)
            player.world.spawnParticle(Particle.SMOKE, player.location.clone().add(0.0, 1.1, 0.0), 12, 0.3, 0.3, 0.3, 0.02)
            sendMessage(player, "gem-fuse-fail")
            null
        }
    }

    private fun writeSocketsAndAttributes(item: ItemStack, sockets: List<SocketedGem>) {
        val meta = item.itemMeta ?: return
        meta.persistentDataContainer.set(socketListKey, PersistentDataType.STRING, serializeSocketList(sockets))

        val totals = LinkedHashMap<Attribute, Double>()
        for (sock in sockets) {
            val def = config.gem(sock.gemId) ?: continue
            val attr = GearUtil.parseAttribute(def.attributeName, Attribute.ATTACK_DAMAGE)
            totals[attr] = (totals[attr] ?: 0.0) + def.bonusForTier(sock.tier)
        }

        val allAttrs = setOf(
            Attribute.ATTACK_DAMAGE,
            Attribute.MAX_HEALTH,
            Attribute.ARMOR,
            Attribute.MOVEMENT_SPEED,
            Attribute.KNOCKBACK_RESISTANCE
        )
        val slotGroup = GearUtil.slotGroupFor(item.type)
        for (attr in allAttrs) {
            val modKey = NamespacedKey(plugin, "gem_attr_${attr.key.key.lowercase(Locale.ROOT)}")
            GearUtil.removeItemAttributeByKey(meta, attr, modKey)
            val total = totals[attr] ?: 0.0
            if (total > 0.0) {
                val mod = AttributeModifier(modKey, total, AttributeModifier.Operation.ADD_NUMBER, slotGroup)
                meta.addAttributeModifier(attr, mod)
            }
        }

        val headerLine = config.socketHeaderLore
            .replace("%used%", sockets.size.toString())
            .replace("%max%", config.maxSockets.toString())
        val lines = mutableListOf(headerLine)
        for (sock in sockets) {
            val def = config.gem(sock.gemId) ?: continue
            val entry = config.socketEntryLore
                .replace("%color%", def.color)
                .replace("%gem%", def.displayName)
                .replace("%tier%", sock.tier.toString())
                .replace("%bonus%", GearUtil.formatDecimal(def.bonusForTier(sock.tier)))
                .replace("%stat%", def.statLabel)
            lines.add(entry)
        }
        val headerPrefix = TextUtil.strip(config.socketHeaderLore.substringBefore("%used%")).trim()
        GearUtil.replaceLoreSection(meta, headerPrefix.ifEmpty { "Gem Sockets" }, " - ", lines)
        item.itemMeta = meta
    }

    private fun sendMessage(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun fusionChance(currentTier: Int, baseChance: Double, decayPerTier: Double): Double {
            val steps = (currentTier - 1).coerceAtLeast(0)
            return (baseChance - steps * decayPerTier).coerceIn(0.10, 1.0)
        }

        fun serializeSocketList(sockets: List<SocketedGem>): String =
            sockets.joinToString(";") { "${it.gemId}:${it.tier}" }

        fun parseSocketList(raw: String): List<SocketedGem> {
            if (raw.isBlank()) return emptyList()
            val out = mutableListOf<SocketedGem>()
            for (part in raw.split(';')) {
                val segs = part.split(':')
                if (segs.size != 2) continue
                val tier = segs[1].toIntOrNull() ?: continue
                if (segs[0].isNotBlank() && tier > 0) {
                    out.add(SocketedGem(segs[0].uppercase(Locale.ROOT), tier))
                }
            }
            return out
        }
    }
}
