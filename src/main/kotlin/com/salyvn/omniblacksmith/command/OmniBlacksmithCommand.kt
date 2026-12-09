package com.salyvn.omniblacksmith.command

import com.mojang.brigadier.arguments.StringArgumentType
import com.salyvn.omniblacksmith.OmniBlacksmithPlugin
import com.salyvn.omniblacksmith.forge.ForgeOutcome
import com.salyvn.omniblacksmith.util.TextUtil
import io.papermc.paper.command.brigadier.Commands
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents
import org.bukkit.Material
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player
import java.util.Locale

class OmniBlacksmithCommand(private val plugin: OmniBlacksmithPlugin) {

    private val validModules = listOf("star-forge", "gem-sockets", "gem-fusion", "item-identify", "set-bonuses", "soulbind")
    private val giveTypes = listOf("unidentified", "ruby", "sapphire", "emerald", "topaz", "onyx", "scroll", "sunforged", "shadowstalker")

    @Suppress("UnstableApiUsage")
    fun register() {
        plugin.lifecycleManager.registerEventHandler(LifecycleEvents.COMMANDS) { event ->
            val root = Commands.literal("blacksmith")
                .requires { it.sender.hasPermission("omniblacksmith.use") || it.sender.hasPermission("omniblacksmith.admin") }
                .executes { ctx ->
                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                    plugin.guiModule.openHub(player)
                    1
                }
                .then(
                    Commands.literal("admin")
                        .requires { it.sender.hasPermission("omniblacksmith.admin") }
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.guiModule.openAdminGui(player)
                            1
                        }
                )
                .then(
                    Commands.literal("forge")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            val hand = player.inventory.itemInMainHand
                            if (hand.type.isAir) {
                                plugin.guiModule.openForgeStation(player)
                                return@executes 1
                            }
                            val hasScroll = player.inventory.contents.any { plugin.starForge.isProtectionScroll(it) }
                            val res = plugin.starForge.attemptEnhance(player, hand, hasScroll)
                            if (res != null) {
                                if (res.consumedProtection) plugin.starForge.consumeInventoryScroll(player)
                                if (res.outcome == ForgeOutcome.DESTROY) {
                                    player.inventory.setItemInMainHand(null)
                                } else {
                                    player.inventory.setItemInMainHand(hand)
                                }
                            }
                            1
                        }
                )
                .then(
                    Commands.literal("socket")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.guiModule.openGemStation(player)
                            1
                        }
                )
                .then(
                    Commands.literal("fuse")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            plugin.guiModule.openGemStation(player)
                            1
                        }
                )
                .then(
                    Commands.literal("identify")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            val hand = player.inventory.itemInMainHand
                            if (!plugin.identify.isUnidentified(hand)) {
                                plugin.guiModule.openIdentifyStation(player)
                                return@executes 1
                            }
                            val appraised = plugin.identify.appraise(player, hand) ?: return@executes 1
                            if (hand.amount > 1) {
                                hand.amount -= 1
                                val rem = player.inventory.addItem(appraised)
                                for (drop in rem.values) player.world.dropItemNaturally(player.location, drop)
                            } else {
                                player.inventory.setItemInMainHand(appraised)
                            }
                            1
                        }
                )
                .then(
                    Commands.literal("sets")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            val summaries = plugin.setBonuses.inspectEquipped(player).filter { it.equippedCount > 0 }
                            sendMsg(player, "sets-header")
                            if (summaries.isEmpty()) {
                                sendMsg(player, "sets-none")
                            } else {
                                for (s in summaries) {
                                    val bonusDesc = when {
                                        s.fourPieceActive -> "2pc + 4pc Active"
                                        s.twoPieceActive -> "2pc Active"
                                        else -> "Inactive"
                                    }
                                    sendMsg(
                                        player,
                                        "sets-entry",
                                        "%color%" to s.definition.color,
                                        "%set%" to s.definition.displayName,
                                        "%pieces%" to s.equippedCount.toString(),
                                        "%bonus%" to bonusDesc
                                    )
                                }
                            }
                            1
                        }
                )
                .then(
                    Commands.literal("soulbind")
                        .executes { ctx ->
                            val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                            val hand = player.inventory.itemInMainHand
                            if (hand.type.isAir) {
                                plugin.guiModule.openSoulbindAltar(player)
                                return@executes 1
                            }
                            if (plugin.soulbind.soulbind(player, hand)) {
                                player.inventory.setItemInMainHand(hand)
                            }
                            1
                        }
                )
                .then(
                    Commands.literal("toggle")
                        .requires { it.sender.hasPermission("omniblacksmith.admin") }
                        .then(
                            Commands.argument("module", StringArgumentType.word())
                                .suggests { _, builder ->
                                    for (m in validModules) builder.suggest(m)
                                    builder.buildFuture()
                                }
                                .executes { ctx ->
                                    val sender = ctx.source.sender
                                    val key = StringArgumentType.getString(ctx, "module").lowercase(Locale.ROOT)
                                    if (key !in validModules) {
                                        sendMsg(sender, "unknown-module", "%module%" to key)
                                        return@executes 1
                                    }
                                    val next = !plugin.suiteConfig.isModuleEnabled(key)
                                    plugin.toggleModule(key, next)
                                    val state = if (next) plugin.suiteConfig.stateEnabledText else plugin.suiteConfig.stateDisabledText
                                    sendMsg(sender, "module-toggled", "%module%" to key, "%state%" to state)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("give")
                        .requires { it.sender.hasPermission("omniblacksmith.admin") }
                        .then(
                            Commands.argument("item", StringArgumentType.word())
                                .suggests { _, builder ->
                                    for (g in giveTypes) builder.suggest(g)
                                    builder.buildFuture()
                                }
                                .executes { ctx ->
                                    val player = requirePlayer(ctx.source.sender) ?: return@executes 1
                                    val type = StringArgumentType.getString(ctx, "item").lowercase(Locale.ROOT)
                                    handleGive(player, type)
                                    1
                                }
                        )
                )
                .then(
                    Commands.literal("reload")
                        .requires { it.sender.hasPermission("omniblacksmith.admin") }
                        .executes { ctx ->
                            plugin.reload()
                            sendMsg(ctx.source.sender, "reloaded")
                            1
                        }
                )
                .then(
                    Commands.literal("version")
                        .executes { ctx ->
                            val latest = plugin.updateChecker.latestVersion ?: plugin.updateChecker.currentVersion
                            sendMsg(
                                ctx.source.sender,
                                "version-info",
                                "%current%" to plugin.updateChecker.currentVersion,
                                "%latest%" to latest
                            )
                            1
                        }
                )
                .build()

            event.registrar().register(root, "OmniBlacksmith unified RPG gear progression commands", listOf("bs", "omniblacksmith", "forge"))
        }
    }

    private fun handleGive(player: Player, type: String) {
        val items = when (type) {
            "unidentified" -> listOf(plugin.identify.createUnidentifiedItem(Material.DIAMOND_SWORD, 1))
            "scroll" -> listOf(plugin.starForge.createProtectionScroll(1))
            "ruby", "sapphire", "emerald", "topaz", "onyx" -> {
                val gem = plugin.gemSockets.createGemItem(type.uppercase(Locale.ROOT), 1, 2)
                if (gem != null) listOf(gem) else emptyList()
            }
            "sunforged" -> plugin.setBonuses.createSetPieces("sunforged_vanguard")
            "shadowstalker" -> plugin.setBonuses.createSetPieces("shadowstalker")
            else -> emptyList()
        }
        if (items.isEmpty()) {
            sendMsg(player, "unknown-item", "%item%" to type)
            return
        }
        for (item in items) {
            val rem = player.inventory.addItem(item)
            for (drop in rem.values) player.world.dropItemNaturally(player.location, drop)
        }
        sendMsg(player, "demo-given", "%item%" to type)
    }

    private fun requirePlayer(sender: CommandSender): Player? {
        val player = sender as? Player
        if (player == null) sendMsg(sender, "player-only")
        return player
    }

    private fun sendMsg(sender: CommandSender, key: String, vararg replacements: Pair<String, String>) {
        var text = plugin.suiteConfig.prefix() + plugin.suiteConfig.message(key)
        for ((k, v) in replacements) text = text.replace(k, v)
        sender.sendMessage(TextUtil.colorize(text))
    }
}
