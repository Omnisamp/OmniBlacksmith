package com.salyvn.omniblacksmith.identify

import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.config.IdentifyRarity
import com.salyvn.omniblacksmith.util.GearKind
import com.salyvn.omniblacksmith.util.GearUtil
import com.salyvn.omniblacksmith.util.TextUtil
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.attribute.Attribute
import org.bukkit.attribute.AttributeModifier
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.EquipmentSlot
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.util.concurrent.ThreadLocalRandom

data class AppraisedRoll(
    val rarity: IdentifyRarity,
    val prefix: String,
    val statBonus: Double
)

class IdentifyModule(
    private val plugin: JavaPlugin,
    private val config: BlacksmithConfig
) : Listener {

    val unidentifiedKey = NamespacedKey(plugin, "unidentified_gear")
    val targetMaterialKey = NamespacedKey(plugin, "unidentified_target_mat")
    val identifiedRarityKey = NamespacedKey(plugin, "identified_rarity")
    private val appraiseAttrKey = NamespacedKey(plugin, "appraised_bonus")

    fun createUnidentifiedItem(targetMaterial: Material? = null, amount: Int = 1): ItemStack {
        val item = ItemStack(config.unidentifiedMaterial, amount.coerceAtLeast(1))
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(config.unidentifiedName))
        if (config.unidentifiedLore.isNotEmpty()) {
            meta.lore(TextUtil.guiLore(config.unidentifiedLore))
        }
        meta.persistentDataContainer.set(unidentifiedKey, PersistentDataType.BYTE, 1.toByte())
        if (targetMaterial != null) {
            meta.persistentDataContainer.set(targetMaterialKey, PersistentDataType.STRING, targetMaterial.name)
        }
        item.itemMeta = meta
        return item
    }

    fun isUnidentified(item: ItemStack?): Boolean {
        val meta = item?.itemMeta ?: return false
        return meta.persistentDataContainer.get(unidentifiedKey, PersistentDataType.BYTE) == 1.toByte()
    }

    fun appraise(player: Player, unidentified: ItemStack): ItemStack? {
        if (!config.itemIdentifyEnabled) {
            sendMessage(player, "module-disabled", "%module%" to "item-identify")
            return null
        }
        if (!isUnidentified(unidentified)) {
            sendMessage(player, "identify-invalid")
            return null
        }

        val rarities = config.identifyRarities
        if (rarities.isEmpty()) return null

        val rng = ThreadLocalRandom.current()
        val roll = rollAppraisal(rarities, rng.nextDouble(), rng.nextDouble(), rng.nextInt(1000))
        val presetMatName = unidentified.itemMeta?.persistentDataContainer?.get(targetMaterialKey, PersistentDataType.STRING)
        val baseMat = if (!presetMatName.isNullOrBlank()) {
            config.parseMaterial(presetMatName, Material.DIAMOND_SWORD)
        } else {
            config.identifyBaseMaterials[rng.nextInt(config.identifyBaseMaterials.size)]
        }

        val result = ItemStack(baseMat, 1)
        val meta = result.itemMeta ?: return result
        val itemLabel = "${roll.prefix} ${GearUtil.prettyMaterialName(baseMat)}"
        meta.displayName(TextUtil.guiComponent("${roll.rarity.color}$itemLabel"))

        val kind = GearUtil.classify(baseMat)
        val attr = if (kind == GearKind.ARMOR) Attribute.ARMOR else Attribute.ATTACK_DAMAGE
        val statLabel = if (kind == GearKind.ARMOR) "Armor" else "Attack Damage"
        val mod = AttributeModifier(appraiseAttrKey, roll.statBonus, AttributeModifier.Operation.ADD_NUMBER, GearUtil.slotGroupFor(baseMat))
        meta.addAttributeModifier(attr, mod)
        meta.persistentDataContainer.set(identifiedRarityKey, PersistentDataType.STRING, roll.rarity.id)

        val bonusFormatted = GearUtil.formatDecimal(roll.statBonus)
        val loreLine = config.rarityLoreLine
            .replace("%color%", roll.rarity.color)
            .replace("%rarity%", roll.rarity.display)
            .replace("%bonus%", bonusFormatted)
            .replace("%stat%", statLabel)
        meta.lore(TextUtil.guiLore(listOf(loreLine)))
        result.itemMeta = meta

        GearUtil.playSound(player, config.appraiseSound, 1.0f, 1.15f)
        player.world.spawnParticle(Particle.TOTEM_OF_UNDYING, player.location.clone().add(0.0, 1.2, 0.0), 18, 0.4, 0.4, 0.4, 0.1)
        sendMessage(
            player,
            "identify-success",
            "%color%" to roll.rarity.color,
            "%rarity%" to roll.rarity.display,
            "%item%" to itemLabel,
            "%bonus%" to bonusFormatted,
            "%stat%" to statLabel
        )
        return result
    }

    @EventHandler
    fun onRightClickUnidentified(event: PlayerInteractEvent) {
        if (!config.itemIdentifyEnabled) return
        if (event.hand != EquipmentSlot.HAND) return
        if (event.action != Action.RIGHT_CLICK_AIR && event.action != Action.RIGHT_CLICK_BLOCK) return
        val item = event.item ?: return
        if (!isUnidentified(item)) return

        event.isCancelled = true
        val player = event.player
        val appraised = appraise(player, item) ?: return
        if (item.amount > 1) {
            item.amount -= 1
            val leftover = player.inventory.addItem(appraised)
            for (drop in leftover.values) {
                player.world.dropItemNaturally(player.location, drop)
            }
        } else {
            player.inventory.setItemInMainHand(appraised)
        }
    }

    private fun sendMessage(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun rollAppraisal(
            rarities: List<IdentifyRarity>,
            rarityRollZeroToOne: Double,
            statRollZeroToOne: Double,
            prefixIndexSeed: Int
        ): AppraisedRoll {
            val totalWeight = rarities.sumOf { it.weight.coerceAtLeast(1) }
            var target = rarityRollZeroToOne.coerceIn(0.0, 0.999999) * totalWeight
            var picked = rarities.last()
            for (r in rarities) {
                target -= r.weight.coerceAtLeast(1)
                if (target < 0.0) {
                    picked = r
                    break
                }
            }
            val span = (picked.statMax - picked.statMin).coerceAtLeast(0.0)
            val bonus = picked.statMin + span * statRollZeroToOne.coerceIn(0.0, 1.0)
            val prefix = if (picked.prefixes.isEmpty()) "Appraised" else picked.prefixes[Math.floorMod(prefixIndexSeed, picked.prefixes.size)]
            return AppraisedRoll(picked, prefix, bonus)
        }
    }
}
