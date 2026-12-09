package com.salyvn.omniblacksmith.gui

import com.salyvn.omniblacksmith.OmniBlacksmithPlugin
import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.config.GuiButtonSpec
import com.salyvn.omniblacksmith.forge.ForgeOutcome
import com.salyvn.omniblacksmith.util.TextUtil
import net.kyori.adventure.text.Component
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryCloseEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder
import org.bukkit.inventory.ItemStack

class BlacksmithGuiModule(
    private val plugin: OmniBlacksmithPlugin,
    private val config: BlacksmithConfig
) : Listener {

    private sealed class StationHolder : InventoryHolder {
        lateinit var backing: Inventory
        override fun getInventory(): Inventory = backing
    }

    private class HubHolder : StationHolder()
    private class ForgeStationHolder : StationHolder()
    private class GemStationHolder : StationHolder()
    private class IdentifyStationHolder : StationHolder()
    private class SetInspectorHolder : StationHolder()
    private class SoulbindAltarHolder : StationHolder()
    private class AdminPanelHolder : StationHolder()

    fun openHub(player: Player) {
        val holder = HubHolder()
        val inv = Bukkit.createInventory(holder, config.hubSize, TextUtil.colorize(config.hubTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        placeHubButton(inv, "star-forge", mapOf("%state%" to stateText(config.starForgeEnabled)))
        placeHubButton(
            inv,
            "gem-station",
            mapOf(
                "%socket_state%" to stateText(config.gemSocketsEnabled),
                "%fusion_state%" to stateText(config.gemFusionEnabled)
            )
        )
        placeHubButton(inv, "identify-station", mapOf("%state%" to stateText(config.itemIdentifyEnabled)))
        placeHubButton(inv, "set-inspector", mapOf("%state%" to stateText(config.setBonusesEnabled)))
        placeHubButton(inv, "soulbind-altar", mapOf("%state%" to stateText(config.soulbindEnabled)))
        if (player.hasPermission("omniblacksmith.admin")) {
            placeHubButton(inv, "admin-shortcut", emptyMap())
        }
        placeHubButton(inv, "close", emptyMap())

        player.openInventory(inv)
    }

    fun openForgeStation(player: Player) {
        if (!config.starForgeEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "star-forge")
            return
        }
        val holder = ForgeStationHolder()
        val inv = Bukkit.createInventory(holder, config.forgeGuiSize, TextUtil.colorize(config.forgeGuiTitle))
        holder.backing = inv
        fillBackground(inv, config.accentMaterial)
        clearSlot(inv, config.forgeGearSlot)
        clearSlot(inv, config.forgeScrollSlot)
        placeButton(inv, config.forgeActionButton)
        placeSimple(inv, config.forgeBackSlot, config.forgeBackMaterial, config.forgeBackName)
        player.openInventory(inv)
    }

    fun openGemStation(player: Player) {
        if (!config.gemSocketsEnabled && !config.gemFusionEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "gem-sockets")
            return
        }
        val holder = GemStationHolder()
        val inv = Bukkit.createInventory(holder, config.gemGuiSize, TextUtil.colorize(config.gemGuiTitle))
        holder.backing = inv
        fillBackground(inv, config.accentMaterial)
        clearSlot(inv, config.gemLeftSlot)
        clearSlot(inv, config.gemRightSlot)
        placeButton(inv, config.gemSocketButton)
        placeButton(inv, config.gemFuseButton)
        placeSimple(inv, config.gemBackSlot, config.gemBackMaterial, config.gemBackName)
        player.openInventory(inv)
    }

    fun openIdentifyStation(player: Player) {
        if (!config.itemIdentifyEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "item-identify")
            return
        }
        val holder = IdentifyStationHolder()
        val inv = Bukkit.createInventory(holder, config.identifyGuiSize, TextUtil.colorize(config.identifyGuiTitle))
        holder.backing = inv
        fillBackground(inv, config.accentMaterial)
        clearSlot(inv, config.identifyInputSlot)
        placeButton(inv, config.identifyActionButton)
        placeSimple(inv, config.identifyBackSlot, config.identifyBackMaterial, config.identifyBackName)
        player.openInventory(inv)
    }

    fun openSetInspector(player: Player) {
        val holder = SetInspectorHolder()
        val inv = Bukkit.createInventory(holder, config.setGuiSize, TextUtil.colorize(config.setGuiTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        val summaries = plugin.setBonuses.inspectEquipped(player)
        for ((index, summary) in summaries.withIndex()) {
            val slot = config.setGuiSlots.getOrNull(index) ?: break
            if (slot !in 0 until inv.size) continue
            val def = summary.definition
            val twoState = if (summary.twoPieceActive) "&aACTIVE" else "&7LOCKED"
            val fourState = if (summary.fourPieceActive) "&aACTIVE" else "&7LOCKED"
            val lore = listOf(
                "&7Equipped: &f${summary.equippedCount} / 4",
                "&72-Piece [$twoState&7]: &f${def.twoPiece.description}",
                "&74-Piece [$fourState&7]: &f${def.fourPiece.description}"
            )
            inv.setItem(slot, buildItem(def.icon, "${def.color}${def.displayName}", lore))
        }
        placeSimple(inv, config.setBackSlot, config.setBackMaterial, config.setBackName)
        player.openInventory(inv)
    }

    fun openSoulbindAltar(player: Player) {
        if (!config.soulbindEnabled) {
            sendMsg(player, "module-disabled", "%module%" to "soulbind")
            return
        }
        val holder = SoulbindAltarHolder()
        val inv = Bukkit.createInventory(holder, config.soulbindGuiSize, TextUtil.colorize(config.soulbindGuiTitle))
        holder.backing = inv
        fillBackground(inv, config.accentMaterial)
        clearSlot(inv, config.soulbindInputSlot)
        placeButton(inv, config.soulbindActionButton)
        placeSimple(inv, config.soulbindBackSlot, config.soulbindBackMaterial, config.soulbindBackName)
        player.openInventory(inv)
    }

    fun openAdminGui(player: Player) {
        val holder = AdminPanelHolder()
        val inv = Bukkit.createInventory(holder, config.adminSize, TextUtil.colorize(config.adminTitle))
        holder.backing = inv
        fillBackground(inv, config.fillerMaterial)

        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (spec.slot !in 0 until inv.size) continue
            val enabled = config.isModuleEnabled(moduleKey)
            val mat = if (enabled) spec.enabledMaterial else spec.disabledMaterial
            val lore = spec.lore.map { it.replace("%state%", stateText(enabled)) }
            inv.setItem(spec.slot, buildItem(mat, spec.name, lore))
        }
        placeButton(inv, config.adminDemoUnidentified)
        placeButton(inv, config.adminDemoGems)
        placeButton(inv, config.adminDemoScroll)
        placeButton(inv, config.adminDemoSet)
        placeButton(inv, config.adminReloadButton)
        placeButton(inv, config.adminBackButton)
        player.openInventory(inv)
    }

    @EventHandler
    fun onClick(event: InventoryClickEvent) {
        val holder = event.view.topInventory.holder as? StationHolder ?: return
        val player = event.whoClicked as? Player ?: return
        val top = event.view.topInventory

        if (event.clickedInventory != top) {
            // Allow normal player inventory manipulation in interactive stations, block shift-clicking into read-only menus.
            val interactive = holder is ForgeStationHolder ||
                holder is GemStationHolder ||
                holder is IdentifyStationHolder ||
                holder is SoulbindAltarHolder
            if (!interactive || event.isShiftClick) {
                event.isCancelled = true
            }
            return
        }

        val slot = event.slot
        when (holder) {
            is HubHolder -> {
                event.isCancelled = true
                handleHubClick(player, slot)
            }
            is ForgeStationHolder -> handleForgeClick(event, player, top, slot)
            is GemStationHolder -> handleGemClick(event, player, top, slot)
            is IdentifyStationHolder -> handleIdentifyClick(event, player, top, slot)
            is SetInspectorHolder -> {
                event.isCancelled = true
                if (slot == config.setBackSlot) openHub(player)
            }
            is SoulbindAltarHolder -> handleSoulbindClick(event, player, top, slot)
            is AdminPanelHolder -> {
                event.isCancelled = true
                handleAdminClick(player, slot)
            }
        }
    }

    @EventHandler
    fun onClose(event: InventoryCloseEvent) {
        val holder = event.inventory.holder as? StationHolder ?: return
        val player = event.player as? Player ?: return
        val inputSlots = when (holder) {
            is ForgeStationHolder -> listOf(config.forgeGearSlot, config.forgeScrollSlot)
            is GemStationHolder -> listOf(config.gemLeftSlot, config.gemRightSlot)
            is IdentifyStationHolder -> listOf(config.identifyInputSlot)
            is SoulbindAltarHolder -> listOf(config.soulbindInputSlot)
            else -> return
        }
        for (slot in inputSlots) {
            if (slot !in 0 until event.inventory.size) continue
            val item = event.inventory.getItem(slot) ?: continue
            if (item.type.isAir) continue
            event.inventory.setItem(slot, null)
            giveOrDrop(player, item)
        }
    }

    private fun handleHubClick(player: Player, slot: Int) {
        when (slot) {
            config.hubButtons["star-forge"]?.slot -> openForgeStation(player)
            config.hubButtons["gem-station"]?.slot -> openGemStation(player)
            config.hubButtons["identify-station"]?.slot -> openIdentifyStation(player)
            config.hubButtons["set-inspector"]?.slot -> openSetInspector(player)
            config.hubButtons["soulbind-altar"]?.slot -> openSoulbindAltar(player)
            config.hubButtons["admin-shortcut"]?.slot -> {
                if (player.hasPermission("omniblacksmith.admin")) openAdminGui(player)
            }
            config.hubButtons["close"]?.slot -> player.closeInventory()
        }
    }

    private fun handleForgeClick(event: InventoryClickEvent, player: Player, top: Inventory, slot: Int) {
        if (slot == config.forgeGearSlot || slot == config.forgeScrollSlot) return
        event.isCancelled = true
        if (slot == config.forgeBackSlot) {
            openHub(player)
            return
        }
        if (slot == config.forgeActionSlot) {
            val gear = top.getItem(config.forgeGearSlot)
            if (gear == null || gear.type.isAir) {
                sendMsg(player, "forge-invalid-item")
                return
            }
            val scrollItem = top.getItem(config.forgeScrollSlot)
            val hasScroll = plugin.starForge.isProtectionScroll(scrollItem)
            val result = plugin.starForge.attemptEnhance(player, gear, hasScroll) ?: return
            if (result.consumedProtection && scrollItem != null) {
                if (scrollItem.amount > 1) scrollItem.amount -= 1 else top.setItem(config.forgeScrollSlot, null)
            }
            if (result.outcome == ForgeOutcome.DESTROY) {
                top.setItem(config.forgeGearSlot, null)
            } else {
                top.setItem(config.forgeGearSlot, gear)
            }
        }
    }

    private fun handleGemClick(event: InventoryClickEvent, player: Player, top: Inventory, slot: Int) {
        if (slot == config.gemLeftSlot || slot == config.gemRightSlot) return
        event.isCancelled = true
        if (slot == config.gemBackSlot) {
            openHub(player)
            return
        }
        val left = top.getItem(config.gemLeftSlot)
        val right = top.getItem(config.gemRightSlot)
        if (slot == config.gemSocketSlot) {
            if (left == null || left.type.isAir) {
                sendMsg(player, "gem-invalid-target")
                return
            }
            if (right == null || right.type.isAir) {
                sendMsg(player, "gem-invalid-gem")
                return
            }
            if (plugin.gemSockets.socketGem(player, left, right)) {
                if (right.amount > 1) right.amount -= 1 else top.setItem(config.gemRightSlot, null)
                top.setItem(config.gemLeftSlot, left)
            }
            return
        }
        if (slot == config.gemFuseSlot) {
            val g1 = plugin.gemSockets.readGem(left)
            val g2 = plugin.gemSockets.readGem(right)
            if (g1 == null || g2 == null || g1.definition.id != g2.definition.id || g1.tier != g2.tier) {
                sendMsg(player, "gem-fuse-invalid")
                return
            }
            if (g1.tier >= config.maxGemTier) {
                sendMsg(player, "gem-fuse-max", "%max%" to config.maxGemTier.toString())
                return
            }
            val result = plugin.gemSockets.fuseGems(player, left, right)
            consumeOne(top, config.gemLeftSlot, left!!)
            consumeOne(top, config.gemRightSlot, right!!)
            if (result != null) {
                if (top.getItem(config.gemLeftSlot) == null) {
                    top.setItem(config.gemLeftSlot, result)
                } else {
                    giveOrDrop(player, result)
                }
            }
        }
    }

    private fun handleIdentifyClick(event: InventoryClickEvent, player: Player, top: Inventory, slot: Int) {
        if (slot == config.identifyInputSlot) return
        event.isCancelled = true
        if (slot == config.identifyBackSlot) {
            openHub(player)
            return
        }
        if (slot == config.identifyActionSlot) {
            val input = top.getItem(config.identifyInputSlot)
            if (input == null || input.type.isAir) {
                sendMsg(player, "identify-invalid")
                return
            }
            val appraised = plugin.identify.appraise(player, input) ?: return
            if (input.amount > 1) {
                input.amount -= 1
                giveOrDrop(player, appraised)
            } else {
                top.setItem(config.identifyInputSlot, appraised)
            }
        }
    }

    private fun handleSoulbindClick(event: InventoryClickEvent, player: Player, top: Inventory, slot: Int) {
        if (slot == config.soulbindInputSlot) return
        event.isCancelled = true
        if (slot == config.soulbindBackSlot) {
            openHub(player)
            return
        }
        if (slot == config.soulbindActionSlot) {
            val input = top.getItem(config.soulbindInputSlot)
            if (plugin.soulbind.soulbind(player, input) && input != null) {
                top.setItem(config.soulbindInputSlot, input)
            }
        }
    }

    private fun handleAdminClick(player: Player, slot: Int) {
        if (!player.hasPermission("omniblacksmith.admin")) {
            player.closeInventory()
            sendMsg(player, "no-permission")
            return
        }
        for ((moduleKey, spec) in config.adminModuleButtons) {
            if (slot == spec.slot) {
                val next = !config.isModuleEnabled(moduleKey)
                plugin.toggleModule(moduleKey, next)
                sendMsg(player, "module-toggled", "%module%" to moduleKey, "%state%" to stateText(next))
                openAdminGui(player)
                return
            }
        }
        when (slot) {
            config.adminDemoUnidentified.slot -> {
                giveOrDrop(player, plugin.identify.createUnidentifiedItem(Material.DIAMOND_SWORD, 1))
                sendMsg(player, "demo-given", "%item%" to "Unidentified Blade")
            }
            config.adminDemoGems.slot -> {
                val ruby = plugin.gemSockets.createGemItem("RUBY", 1, 2)
                if (ruby != null) giveOrDrop(player, ruby)
                sendMsg(player, "demo-given", "%item%" to "2x Ruby Gemstone (Tier 1)")
            }
            config.adminDemoScroll.slot -> {
                giveOrDrop(player, plugin.starForge.createProtectionScroll(1))
                sendMsg(player, "demo-given", "%item%" to "Protection Scroll")
            }
            config.adminDemoSet.slot -> {
                for (piece in plugin.setBonuses.createSetPieces("sunforged_vanguard")) {
                    giveOrDrop(player, piece)
                }
                sendMsg(player, "demo-given", "%item%" to "Sunforged Vanguard Set")
            }
            config.adminReloadButton.slot -> {
                plugin.reload()
                sendMsg(player, "reloaded")
                openAdminGui(player)
            }
            config.adminBackButton.slot -> openHub(player)
        }
    }

    private fun placeHubButton(inv: Inventory, key: String, replacements: Map<String, String>) {
        val spec = config.hubButtons[key] ?: return
        if (spec.slot !in 0 until inv.size) return
        val lore = spec.lore.map { line ->
            var out = line
            for ((k, v) in replacements) out = out.replace(k, v)
            out
        }
        inv.setItem(spec.slot, buildItem(spec.material, spec.name, lore))
    }

    private fun placeButton(inv: Inventory, spec: GuiButtonSpec) {
        if (spec.slot !in 0 until inv.size) return
        inv.setItem(spec.slot, buildItem(spec.material, spec.name, spec.lore))
    }

    private fun placeSimple(inv: Inventory, slot: Int, material: Material, name: String) {
        if (slot !in 0 until inv.size) return
        inv.setItem(slot, buildItem(material, name, emptyList()))
    }

    private fun clearSlot(inv: Inventory, slot: Int) {
        if (slot in 0 until inv.size) inv.setItem(slot, null)
    }

    private fun fillBackground(inv: Inventory, mat: Material) {
        val filler = ItemStack(mat)
        val meta = filler.itemMeta
        if (meta != null) {
            meta.displayName(Component.empty())
            filler.itemMeta = meta
        }
        for (i in 0 until inv.size) inv.setItem(i, filler)
    }

    private fun buildItem(material: Material, name: String, lore: List<String>): ItemStack {
        val item = ItemStack(material)
        val meta = item.itemMeta ?: return item
        meta.displayName(TextUtil.guiComponent(name))
        if (lore.isNotEmpty()) meta.lore(TextUtil.guiLore(lore))
        item.itemMeta = meta
        return item
    }

    private fun consumeOne(inv: Inventory, slot: Int, stack: ItemStack) {
        if (stack.amount > 1) {
            stack.amount -= 1
            inv.setItem(slot, stack)
        } else {
            inv.setItem(slot, null)
        }
    }

    private fun giveOrDrop(player: Player, item: ItemStack) {
        val leftover = player.inventory.addItem(item)
        for (drop in leftover.values) {
            player.world.dropItemNaturally(player.location, drop)
        }
    }

    private fun stateText(enabled: Boolean): String =
        if (enabled) config.stateEnabledText else config.stateDisabledText

    private fun sendMsg(player: Player, key: String, vararg replacements: Pair<String, String>) {
        var text = config.prefix() + config.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        player.sendMessage(TextUtil.colorize(text))
    }
}
