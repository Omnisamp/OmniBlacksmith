package com.salyvn.omniblacksmith.forge

import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.config.ForgeOdds
import com.salyvn.omniblacksmith.util.GearKind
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
import java.util.concurrent.ThreadLocalRandom

enum class ForgeOutcome {
    SUCCESS,
    PROTECTED,
    KEEP,
    DOWNGRADE,
    DESTROY
}

data class ForgeRollResult(
    val outcome: ForgeOutcome,
    val previousLevel: Int,
    val newLevel: Int,
    val consumedProtection: Boolean
)

class StarForgeModule(
    private val plugin: JavaPlugin,
    private val config: BlacksmithConfig
) {

    val starLevelKey = NamespacedKey(plugin, "star_level")
    val scrollKey = NamespacedKey(plugin, "protection_scroll")
    private val attackModifierKey = NamespacedKey(plugin, "star_forge_attack")
    private val armorModifierKey = NamespacedKey(plugin, "star_forge_armor")

    fun starLevel(item: ItemStack?): Int {
        val meta = item?.itemMeta ?: return 0
        return meta.persistentDataContainer.get(starLevelKey, PersistentDataType.INTEGER) ?: 0
    }

    fun isProtectionScroll(item: ItemStack?): Boolean {
        val meta = item?.itemMeta ?: return false
        return meta.persistentDataContainer.get(scrollKey, PersistentDataType.BYTE) == 1.toByte()
    }

    fun createProtectionScroll(amount: Int = 1): ItemStack {
        val item = ItemStack(config.protectionScrollMaterial, amount.coerceAtLeast(1))
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(config.protectionScrollName))
        if (config.protectionScrollLore.isNotEmpty()) {
            meta.lore(TextUtil.guiLore(config.protectionScrollLore))
        }
        meta.persistentDataContainer.set(scrollKey, PersistentDataType.BYTE, 1.toByte())
        item.itemMeta = meta
        return item
    }

    fun attemptEnhance(player: Player, target: ItemStack, hasProtectionScroll: Boolean): ForgeRollResult? {
        if (!config.starForgeEnabled) {
            sendMessage(player, "module-disabled", "%module%" to "star-forge")
            return null
        }
        if (!GearUtil.isEnhanceable(target)) {
            sendMessage(player, "forge-invalid-item")
            return null
        }
        val current = starLevel(target)
        if (current >= config.forgeMaxLevel) {
            sendMessage(player, "forge-max-level", "%max%" to config.forgeMaxLevel.toString())
            return null
        }

        val odds = config.oddsFor(current + 1)
        val roll = ThreadLocalRandom.current().nextDouble()
        val result = evaluateRoll(current, odds, roll, hasProtectionScroll)

        when (result.outcome) {
            ForgeOutcome.SUCCESS -> {
                applyStarLevel(target, result.newLevel)
                GearUtil.playSound(player, config.forgeSuccessSound, 1.0f, 1.15f)
                player.world.spawnParticle(Particle.HAPPY_VILLAGER, player.location.clone().add(0.0, 1.2, 0.0), 16, 0.4, 0.4, 0.4, 0.02)
                sendMessage(player, "forge-success", "%level%" to result.newLevel.toString())
            }
            ForgeOutcome.PROTECTED -> {
                GearUtil.playSound(player, config.forgeFailSound, 0.9f, 1.25f)
                player.world.spawnParticle(Particle.ENCHANT, player.location.clone().add(0.0, 1.2, 0.0), 20, 0.4, 0.4, 0.4, 0.1)
                sendMessage(player, "forge-protected", "%level%" to result.newLevel.toString())
            }
            ForgeOutcome.KEEP -> {
                GearUtil.playSound(player, config.forgeFailSound, 0.9f, 0.9f)
                player.world.spawnParticle(Particle.SMOKE, player.location.clone().add(0.0, 1.1, 0.0), 12, 0.3, 0.3, 0.3, 0.02)
                sendMessage(player, "forge-fail-keep", "%level%" to result.newLevel.toString())
            }
            ForgeOutcome.DOWNGRADE -> {
                applyStarLevel(target, result.newLevel)
                GearUtil.playSound(player, config.forgeFailSound, 1.0f, 0.7f)
                player.world.spawnParticle(Particle.LARGE_SMOKE, player.location.clone().add(0.0, 1.1, 0.0), 14, 0.3, 0.3, 0.3, 0.03)
                sendMessage(player, "forge-downgrade", "%level%" to result.newLevel.toString())
            }
            ForgeOutcome.DESTROY -> {
                GearUtil.playSound(player, config.forgeDestroySound, 0.8f, 0.8f)
                player.world.spawnParticle(Particle.FLAME, player.location.clone().add(0.0, 1.1, 0.0), 24, 0.5, 0.4, 0.5, 0.06)
                sendMessage(player, "forge-destroyed")
            }
        }
        return result
    }

    fun applyStarLevel(item: ItemStack, level: Int) {
        val clamped = level.coerceIn(0, config.forgeMaxLevel)
        val meta = item.itemMeta ?: return
        meta.persistentDataContainer.set(starLevelKey, PersistentDataType.INTEGER, clamped)

        GearUtil.removeItemAttributeByKey(meta, Attribute.ATTACK_DAMAGE, attackModifierKey)
        GearUtil.removeItemAttributeByKey(meta, Attribute.ARMOR, armorModifierKey)

        val kind = GearUtil.classify(item.type)
        val slotGroup = GearUtil.slotGroupFor(item.type)
        val bonus = computeBonus(kind, clamped, config.forgeAttackPerLevel, config.forgeArmorPerLevel)
        if (clamped > 0 && bonus > 0.0) {
            val attr = if (kind == GearKind.ARMOR) Attribute.ARMOR else Attribute.ATTACK_DAMAGE
            val key = if (kind == GearKind.ARMOR) armorModifierKey else attackModifierKey
            val mod = AttributeModifier(key, bonus, AttributeModifier.Operation.ADD_NUMBER, slotGroup)
            meta.addAttributeModifier(attr, mod)
        }

        val marker = TextUtil.strip(config.forgeLoreLine.substringBefore("%level%")).trim()
        val line = config.forgeLoreLine
            .replace("%level%", clamped.toString())
            .replace("%bonus%", GearUtil.formatDecimal(bonus))
        GearUtil.replaceOrAppendLore(meta, marker.ifEmpty { "Star-Force:" }, line)
        item.itemMeta = meta
    }

    fun consumeInventoryScroll(player: Player): Boolean {
        val inv = player.inventory
        for (i in 0 until inv.size) {
            val stack = inv.getItem(i) ?: continue
            if (isProtectionScroll(stack)) {
                if (stack.amount > 1) {
                    stack.amount -= 1
                } else {
                    inv.setItem(i, null)
                }
                return true
            }
        }
        return false
    }

    private fun sendMessage(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) {
            text = text.replace(k, v)
        }
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun computeBonus(kind: GearKind, level: Int, attackPerLevel: Double, armorPerLevel: Double): Double {
            if (level <= 0) return 0.0
            val perLevel = if (kind == GearKind.ARMOR) armorPerLevel else attackPerLevel
            return level * perLevel
        }

        fun evaluateRoll(currentLevel: Int, odds: ForgeOdds, roll: Double, protected: Boolean): ForgeRollResult {
            val clampedRoll = roll.coerceIn(0.0, 0.999999)
            if (clampedRoll < odds.success) {
                return ForgeRollResult(ForgeOutcome.SUCCESS, currentLevel, currentLevel + 1, false)
            }
            val failThresholdDestroy = odds.success + odds.destroy
            if (odds.destroy > 0.0 && clampedRoll < failThresholdDestroy) {
                return if (protected) {
                    ForgeRollResult(ForgeOutcome.PROTECTED, currentLevel, currentLevel, true)
                } else {
                    ForgeRollResult(ForgeOutcome.DESTROY, currentLevel, 0, false)
                }
            }
            val failThresholdDowngrade = failThresholdDestroy + odds.downgrade
            if (odds.downgrade > 0.0 && clampedRoll < failThresholdDowngrade && currentLevel > 0) {
                return if (protected) {
                    ForgeRollResult(ForgeOutcome.PROTECTED, currentLevel, currentLevel, true)
                } else {
                    ForgeRollResult(ForgeOutcome.DOWNGRADE, currentLevel, (currentLevel - 1).coerceAtLeast(0), false)
                }
            }
            return ForgeRollResult(ForgeOutcome.KEEP, currentLevel, currentLevel, false)
        }
    }
}
