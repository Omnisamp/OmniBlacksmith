package com.salyvn.omniblacksmith.soulbind

import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.util.GearUtil
import com.salyvn.omniblacksmith.util.TextUtil
import org.bukkit.NamespacedKey
import org.bukkit.Particle
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.EventPriority
import org.bukkit.event.Listener
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityPickupItemEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerRespawnEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.persistence.PersistentDataType
import org.bukkit.plugin.java.JavaPlugin
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

data class SoulbindOwner(
    val uuid: UUID,
    val name: String
)

class SoulbindModule(
    private val plugin: JavaPlugin,
    private val config: BlacksmithConfig
) : Listener {

    val ownerUuidKey = NamespacedKey(plugin, "soulbound_owner_uuid")
    val ownerNameKey = NamespacedKey(plugin, "soulbound_owner_name")

    private val pendingRestore = ConcurrentHashMap<UUID, MutableList<ItemStack>>()

    fun ownerOf(item: ItemStack?): SoulbindOwner? {
        val meta = item?.itemMeta ?: return null
        val rawUuid = meta.persistentDataContainer.get(ownerUuidKey, PersistentDataType.STRING) ?: return null
        val uuid = runCatching { UUID.fromString(rawUuid) }.getOrNull() ?: return null
        val name = meta.persistentDataContainer.get(ownerNameKey, PersistentDataType.STRING) ?: "Unknown"
        return SoulbindOwner(uuid, name)
    }

    fun soulbind(player: Player, item: ItemStack?): Boolean {
        if (!config.soulbindEnabled) {
            sendMessage(player, "module-disabled", "%module%" to "soulbind")
            return false
        }
        if (item == null || item.type.isAir) {
            sendMessage(player, "soulbind-invalid")
            return false
        }
        val existing = ownerOf(item)
        if (existing != null) {
            sendMessage(player, "soulbind-already", "%owner%" to existing.name)
            return false
        }
        val meta = item.itemMeta ?: return false
        meta.persistentDataContainer.set(ownerUuidKey, PersistentDataType.STRING, player.uniqueId.toString())
        meta.persistentDataContainer.set(ownerNameKey, PersistentDataType.STRING, player.name)
        val line = config.soulbindLoreLine.replace("%owner%", player.name)
        val marker = TextUtil.strip(config.soulbindLoreLine.substringBefore("%owner%")).trim()
        GearUtil.replaceOrAppendLore(meta, marker.ifEmpty { "Soulbound to:" }, line)
        item.itemMeta = meta

        GearUtil.playSound(player, config.soulbindSound, 0.9f, 1.2f)
        player.world.spawnParticle(Particle.SOUL_FIRE_FLAME, player.location.clone().add(0.0, 1.2, 0.0), 16, 0.35, 0.35, 0.35, 0.03)
        sendMessage(player, "soulbind-success", "%owner%" to player.name)
        return true
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onDeath(event: PlayerDeathEvent) {
        if (!config.soulbindEnabled || !config.soulbindKeepOnDeath) return
        if (event.keepInventory) return

        val player = event.player
        val kept = mutableListOf<ItemStack>()
        val iter = event.drops.iterator()
        while (iter.hasNext()) {
            val drop = iter.next()
            val owner = ownerOf(drop) ?: continue
            if (owner.uuid == player.uniqueId) {
                kept.add(drop.clone())
                iter.remove()
            }
        }
        if (kept.isNotEmpty()) {
            pendingRestore.computeIfAbsent(player.uniqueId) { mutableListOf() }.addAll(kept)
        }
    }

    @EventHandler
    fun onRespawn(event: PlayerRespawnEvent) {
        if (!config.soulbindEnabled) return
        val player = event.player
        val saved = pendingRestore.remove(player.uniqueId) ?: return
        if (saved.isEmpty()) return

        player.scheduler.run(plugin, { _ ->
            if (!player.isOnline) return@run
            for (item in saved) {
                val leftover = player.inventory.addItem(item)
                for (rem in leftover.values) {
                    player.world.dropItemNaturally(player.location, rem)
                }
            }
            sendMessage(player, "soulbind-restored", "%count%" to saved.size.toString())
        }, null)
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onPickup(event: EntityPickupItemEvent) {
        if (!config.soulbindEnabled || !config.soulbindBlockOtherPickup) return
        val player = event.entity as? Player ?: return
        val owner = ownerOf(event.item.itemStack) ?: return
        if (!canAccess(player.uniqueId, owner.uuid, player.hasPermission("omniblacksmith.admin"))) {
            event.isCancelled = true
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onInteract(event: PlayerInteractEvent) {
        if (!config.soulbindEnabled || !config.soulbindBlockOtherUse) return
        val item = event.item ?: return
        val owner = ownerOf(item) ?: return
        val player = event.player
        if (!canAccess(player.uniqueId, owner.uuid, player.hasPermission("omniblacksmith.admin"))) {
            event.isCancelled = true
            sendMessage(player, "soulbind-blocked", "%owner%" to owner.name)
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    fun onAttack(event: EntityDamageByEntityEvent) {
        if (!config.soulbindEnabled || !config.soulbindBlockOtherUse) return
        val player = event.damager as? Player ?: return
        val item = player.inventory.itemInMainHand
        val owner = ownerOf(item) ?: return
        if (!canAccess(player.uniqueId, owner.uuid, player.hasPermission("omniblacksmith.admin"))) {
            event.isCancelled = true
            sendMessage(player, "soulbind-blocked", "%owner%" to owner.name)
        }
    }

    private fun sendMessage(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }

    companion object {
        fun canAccess(actorId: UUID, ownerId: UUID, isAdmin: Boolean): Boolean =
            actorId == ownerId || isAdmin
    }
}
