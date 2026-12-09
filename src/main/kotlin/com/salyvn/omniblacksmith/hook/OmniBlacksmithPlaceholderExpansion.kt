package com.salyvn.omniblacksmith.hook

import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.forge.StarForgeModule
import com.salyvn.omniblacksmith.gem.GemSocketModule
import com.salyvn.omniblacksmith.set.SetBonusModule
import me.clip.placeholderapi.expansion.PlaceholderExpansion
import org.bukkit.OfflinePlayer
import org.bukkit.entity.Player

class OmniBlacksmithPlaceholderExpansion(
    private val pluginVersion: String,
    private val config: BlacksmithConfig,
    private val starForge: StarForgeModule,
    private val gemSockets: GemSocketModule,
    private val setBonuses: SetBonusModule
) : PlaceholderExpansion() {

    override fun getIdentifier(): String = "omniblacksmith"
    override fun getAuthor(): String = "SalyVn"
    override fun getVersion(): String = pluginVersion
    override fun persist(): Boolean = true

    override fun onRequest(player: OfflinePlayer?, params: String): String? {
        if (params.startsWith("module_", ignoreCase = true)) {
            val moduleKey = params.substring("module_".length).replace('_', '-')
            return if (config.isModuleEnabled(moduleKey)) "enabled" else "disabled"
        }
        val online = player?.player as? Player ?: return null
        return when (params.lowercase()) {
            "hand_stars" -> starForge.starLevel(online.inventory.itemInMainHand).toString()
            "hand_gems" -> gemSockets.socketedGems(online.inventory.itemInMainHand).size.toString()
            "active_sets" -> setBonuses.activeSetCount(online.uniqueId).toString()
            else -> null
        }
    }
}
