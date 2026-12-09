package com.salyvn.omniblacksmith.util

import net.kyori.adventure.text.Component
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Registry
import org.bukkit.Sound
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player
import org.bukkit.inventory.EquipmentSlotGroup
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import java.util.Locale

enum class GearKind {
    WEAPON,
    ARMOR,
    OTHER
}

object GearUtil {

    fun classify(material: Material): GearKind {
        val name = material.name
        return when {
            name.endsWith("_SWORD") ||
                name.endsWith("_AXE") ||
                name == "TRIDENT" ||
                name == "MACE" ||
                name == "BOW" ||
                name == "CROSSBOW" -> GearKind.WEAPON
            name.endsWith("_HELMET") ||
                name.endsWith("_CHESTPLATE") ||
                name.endsWith("_LEGGINGS") ||
                name.endsWith("_BOOTS") ||
                name == "ELYTRA" ||
                name == "TURTLE_HELMET" -> GearKind.ARMOR
            else -> GearKind.OTHER
        }
    }

    fun isEnhanceable(item: ItemStack?): Boolean {
        if (item == null || item.type.isAir) return false
        if (classify(item.type) != GearKind.OTHER) return true
        return isMmoItem(item)
    }

    fun isMmoItem(item: ItemStack?): Boolean {
        val meta = item?.itemMeta ?: return false
        val pdc = meta.persistentDataContainer
        return pdc.keys.any { key ->
            val raw = key.key.uppercase(Locale.ROOT)
            raw.startsWith("MMOITEMS_") || key.namespace.equals("mmoitems", ignoreCase = true)
        }
    }

    fun slotGroupFor(material: Material): EquipmentSlotGroup {
        val name = material.name
        return when {
            name.endsWith("_HELMET") || name == "TURTLE_HELMET" -> EquipmentSlotGroup.HEAD
            name.endsWith("_CHESTPLATE") || name == "ELYTRA" -> EquipmentSlotGroup.CHEST
            name.endsWith("_LEGGINGS") -> EquipmentSlotGroup.LEGS
            name.endsWith("_BOOTS") -> EquipmentSlotGroup.FEET
            else -> EquipmentSlotGroup.MAINHAND
        }
    }

    fun parseAttribute(name: String, fallback: Attribute): Attribute {
        return when (name.uppercase(Locale.ROOT)) {
            "ATTACK_DAMAGE", "GENERIC_ATTACK_DAMAGE" -> Attribute.ATTACK_DAMAGE
            "MAX_HEALTH", "GENERIC_MAX_HEALTH" -> Attribute.MAX_HEALTH
            "ARMOR", "GENERIC_ARMOR" -> Attribute.ARMOR
            "ARMOR_TOUGHNESS", "GENERIC_ARMOR_TOUGHNESS" -> Attribute.ARMOR_TOUGHNESS
            "MOVEMENT_SPEED", "GENERIC_MOVEMENT_SPEED" -> Attribute.MOVEMENT_SPEED
            "KNOCKBACK_RESISTANCE", "GENERIC_KNOCKBACK_RESISTANCE" -> Attribute.KNOCKBACK_RESISTANCE
            else -> fallback
        }
    }

    fun removeItemAttributeByKey(meta: ItemMeta, attribute: Attribute, key: NamespacedKey) {
        val existing = meta.getAttributeModifiers(attribute) ?: return
        val toRemove = existing.filter { it.key == key }
        for (mod in toRemove) {
            meta.removeAttributeModifier(attribute, mod)
        }
    }

    fun playSound(player: Player, soundKey: String, volume: Float = 1.0f, pitch: Float = 1.0f) {
        val normalized = soundKey.lowercase(Locale.ROOT).replace('_', '.')
        val key = NamespacedKey.fromString(normalized) ?: NamespacedKey.minecraft(normalized)
        val sound: Sound? = Registry.SOUNDS.get(key)
        if (sound != null) {
            player.playSound(player.location, sound, volume, pitch)
        }
    }

    fun replaceOrAppendLore(meta: ItemMeta, markerPlainPrefix: String, newLine: String) {
        val current = (meta.lore() ?: emptyList()).toMutableList()
        val idx = current.indexOfFirst { TextUtil.plain(it).startsWith(markerPlainPrefix) }
        val comp = TextUtil.guiComponent(newLine)
        if (idx >= 0) {
            current[idx] = comp
        } else {
            current.add(comp)
        }
        meta.lore(current)
    }

    fun replaceLoreSection(meta: ItemMeta, headerPlainPrefix: String, entryPlainPrefix: String, newLines: List<String>) {
        val current = (meta.lore() ?: emptyList()).toMutableList()
        val filtered = mutableListOf<Component>()
        var skipping = false
        for (line in current) {
            val plain = TextUtil.plain(line)
            if (plain.startsWith(headerPlainPrefix)) {
                skipping = true
                continue
            }
            if (skipping && plain.startsWith(entryPlainPrefix)) {
                continue
            }
            skipping = false
            filtered.add(line)
        }
        for (raw in newLines) {
            filtered.add(TextUtil.guiComponent(raw))
        }
        meta.lore(filtered)
    }

    fun formatDecimal(value: Double): String {
        val rounded = kotlin.math.round(value * 100.0) / 100.0
        return if (rounded == rounded.toLong().toDouble()) {
            rounded.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", rounded).trimEnd('0').trimEnd('.')
        }
    }

    fun prettyMaterialName(material: Material): String =
        material.name.lowercase(Locale.ROOT).split('_').joinToString(" ") { part ->
            part.replaceFirstChar { it.uppercaseChar() }
        }
}
