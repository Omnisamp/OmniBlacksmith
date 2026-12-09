package com.salyvn.omniblacksmith.set

import com.salyvn.omniblacksmith.config.ArmorSetDefinition
import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.config.SetTierBonus
import com.salyvn.omniblacksmith.util.GearUtil
import com.salyvn.omniblacksmith.util.TextUtil
import io.papermc.paper.threadedregions.scheduler.ScheduledTask
import org.bukkit.Bukkit
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerQuitEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import org.bukkit.potion.PotionEffect
import org.bukkit.potion.PotionEffectType
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicReference

data class ActiveSetSummary(
    val definition: ArmorSetDefinition,
    val equippedCount: Int,
    val twoPieceActive: Boolean,
    val fourPieceActive: Boolean
)

class SetBonusModule(
    private val plugin: JavaPlugin,
    private val config: BlacksmithConfig
) : Listener {

    val setIdKey = NamespacedKey(plugin, "armor_set_id")
    private val healthKey = NamespacedKey(plugin, "set_bonus_health")
    private val attackKey = NamespacedKey(plugin, "set_bonus_attack")
    private val armorKey = NamespacedKey(plugin, "set_bonus_armor")
    private val speedKey = NamespacedKey(plugin, "set_bonus_speed")

    private val activeCache = ConcurrentHashMap<UUID, List<ActiveSetSummary>>()
    private val tickTask = AtomicReference<ScheduledTask?>(null)

    fun start() {
        stop()
        val interval = config.setRefreshTicks
        val task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(plugin, { _ ->
            for (player in Bukkit.getOnlinePlayers()) {
                player.scheduler.run(plugin, { _ ->
                    if (!player.isOnline) return@run
                    if (config.setBonusesEnabled) {
                        refreshPlayer(player)
                    } else {
                        clearModifiers(player)
                        activeCache.remove(player.uniqueId)
                    }
                }, null)
            }
        }, interval, interval)
        tickTask.set(task)
    }

    fun stop() {
        tickTask.getAndSet(null)?.cancel()
    }

    fun clearAllOnline() {
        for (player in Bukkit.getOnlinePlayers()) {
            if (plugin.isEnabled) {
                player.scheduler.run(plugin, { _ ->
                    if (player.isOnline) clearModifiers(player)
                }, null)
            } else if (Bukkit.isPrimaryThread() && player.isOnline) {
                clearModifiers(player)
            }
        }
        activeCache.clear()
    }

    fun activeSummaries(playerId: UUID): List<ActiveSetSummary> = activeCache[playerId] ?: emptyList()

    fun activeSetCount(playerId: UUID): Int = activeSummaries(playerId).count { it.twoPieceActive }

    fun createSetPieces(setId: String): List<ItemStack> {
        val def = config.armorSet(setId) ?: return emptyList()
        return def.pieces.map { spec ->
            val item = ItemStack(spec.material, 1)
            val meta = item.itemMeta
            if (meta != null) {
                meta.displayName(TextUtil.guiComponent(spec.name))
                val setLine = config.setLoreLine
                    .replace("%color%", def.color)
                    .replace("%set%", def.displayName)
                val loreLines = listOf(
                    setLine,
                    "&72-Piece: &f${def.twoPiece.description}",
                    "&74-Piece: &f${def.fourPiece.description}"
                )
                meta.lore(TextUtil.guiLore(loreLines))
                meta.persistentDataContainer.set(setIdKey, PersistentDataType.STRING, def.id)
                item.itemMeta = meta
            }
            item
        }
    }

    fun inspectEquipped(player: Player): List<ActiveSetSummary> {
        val counts = LinkedHashMap<String, Int>()
        val inv = player.inventory
        val worn = listOf(inv.helmet, inv.chestplate, inv.leggings, inv.boots, inv.itemInMainHand)
        for (item in worn) {
            val id = readSetId(item) ?: continue
            counts[id] = (counts[id] ?: 0) + 1
        }
        return evaluateActiveSets(counts, config.armorSets)
    }

    fun refreshPlayer(player: Player) {
        val summaries = inspectEquipped(player)
        activeCache[player.uniqueId] = summaries

        var addHealth = 0.0
        var addAttack = 0.0
        var addArmor = 0.0
        var addSpeed = 0.0
        val potions = mutableListOf<Pair<String, Int>>()

        for (summary in summaries) {
            if (summary.twoPieceActive) {
                val b = summary.definition.twoPiece
                addHealth += b.maxHealth
                addAttack += b.attackDamage
                addArmor += b.armor
                addSpeed += b.movementSpeed
                if (b.potionName.isNotBlank()) potions.add(b.potionName to b.potionAmplifier)
            }
            if (summary.fourPieceActive) {
                val b = summary.definition.fourPiece
                addHealth += b.maxHealth
                addAttack += b.attackDamage
                addArmor += b.armor
                addSpeed += b.movementSpeed
                if (b.potionName.isNotBlank()) potions.add(b.potionName to b.potionAmplifier)
            }
        }

        applyPlayerAttribute(player, Attribute.MAX_HEALTH, healthKey, addHealth)
        applyPlayerAttribute(player, Attribute.ATTACK_DAMAGE, attackKey, addAttack)
        applyPlayerAttribute(player, Attribute.ARMOR, armorKey, addArmor)
        applyPlayerAttribute(player, Attribute.MOVEMENT_SPEED, speedKey, addSpeed)

        val durationTicks = (config.setRefreshTicks + 60L).toInt()
        for ((potionName, amp) in potions) {
            val type = resolvePotionType(potionName) ?: continue
            player.addPotionEffect(PotionEffect(type, durationTicks, amp.coerceAtLeast(0), true, false, true))
        }
    }

    fun clearModifiers(player: Player) {
        applyPlayerAttribute(player, Attribute.MAX_HEALTH, healthKey, 0.0)
        applyPlayerAttribute(player, Attribute.ATTACK_DAMAGE, attackKey, 0.0)
        applyPlayerAttribute(player, Attribute.ARMOR, armorKey, 0.0)
        applyPlayerAttribute(player, Attribute.MOVEMENT_SPEED, speedKey, 0.0)
    }

    private fun readSetId(item: ItemStack?): String? {
        val meta = item?.itemMeta ?: return null
        return meta.persistentDataContainer.get(setIdKey, PersistentDataType.STRING)?.lowercase(Locale.ROOT)
    }

    private fun applyPlayerAttribute(player: Player, attribute: Attribute, key: NamespacedKey, value: Double) {
        val inst = player.getAttribute(attribute) ?: return
        inst.removeModifier(key)
        if (value != 0.0) {
            inst.addModifier(AttributeModifier(key, value, AttributeModifier.Operation.ADD_NUMBER))
        }
    }

    private fun resolvePotionType(raw: String): PotionEffectType? {
        val normalized = raw.trim().lowercase(Locale.ROOT)
        val key = NamespacedKey.fromString(normalized) ?: NamespacedKey.minecraft(normalized)
        return Registry.POTION_EFFECT_TYPE.get(key)
    }

    @EventHandler
    fun onQuit(event: PlayerQuitEvent) {
        clearModifiers(event.player)
        activeCache.remove(event.player.uniqueId)
    }

    companion object {
        fun evaluateActiveSets(
            equippedCounts: Map<String, Int>,
            definitions: Map<String, ArmorSetDefinition>
        ): List<ActiveSetSummary> {
            val list = mutableListOf<ActiveSetSummary>()
            for ((id, def) in definitions) {
                val count = equippedCounts[id] ?: 0
                list.add(
                    ActiveSetSummary(
                        definition = def,
                        equippedCount = count,
                        twoPieceActive = count >= 2,
                        fourPieceActive = count >= 4
                    )
                )
            }
            return list
        }

        fun sumTierBonuses(summaries: List<ActiveSetSummary>): SetTierBonus {
            var hp = 0.0
            var atk = 0.0
            var arm = 0.0
            var spd = 0.0
            for (s in summaries) {
                if (s.twoPieceActive) {
                    hp += s.definition.twoPiece.maxHealth
                    atk += s.definition.twoPiece.attackDamage
                    arm += s.definition.twoPiece.armor
                    spd += s.definition.twoPiece.movementSpeed
                }
                if (s.fourPieceActive) {
                    hp += s.definition.fourPiece.maxHealth
                    atk += s.definition.fourPiece.attackDamage
                    arm += s.definition.fourPiece.armor
                    spd += s.definition.fourPiece.movementSpeed
                }
            }
            return SetTierBonus("", hp, atk, arm, spd, "", 0)
        }
    }
}
