package com.salyvn.omniblacksmith

import com.salyvn.omniblacksmith.command.OmniBlacksmithCommand
import com.salyvn.omniblacksmith.config.BlacksmithConfig
import com.salyvn.omniblacksmith.forge.StarForgeModule
import com.salyvn.omniblacksmith.gem.GemSocketModule
import com.salyvn.omniblacksmith.gui.BlacksmithGuiModule
import com.salyvn.omniblacksmith.hook.OmniBlacksmithPlaceholderExpansion
import com.salyvn.omniblacksmith.identify.IdentifyModule
import com.salyvn.omniblacksmith.set.SetBonusModule
import com.salyvn.omniblacksmith.soulbind.SoulbindModule
import com.salyvn.omniblacksmith.update.UpdateChecker
import org.bukkit.Bukkit
import org.bukkit.plugin.java.JavaPlugin

class OmniBlacksmithPlugin : JavaPlugin() {

    lateinit var suiteConfig: BlacksmithConfig
        private set
    lateinit var starForge: StarForgeModule
        private set
    lateinit var gemSockets: GemSocketModule
        private set
    lateinit var identify: IdentifyModule
        private set
    lateinit var setBonuses: SetBonusModule
        private set
    lateinit var soulbind: SoulbindModule
        private set
    lateinit var guiModule: BlacksmithGuiModule
        private set
    lateinit var updateChecker: UpdateChecker
        private set

    override fun onEnable() {
        saveDefaultConfig()
        suiteConfig = BlacksmithConfig(this)
        suiteConfig.load()

        starForge = StarForgeModule(this, suiteConfig)
        gemSockets = GemSocketModule(this, suiteConfig)
        identify = IdentifyModule(this, suiteConfig)
        setBonuses = SetBonusModule(this, suiteConfig)
        soulbind = SoulbindModule(this, suiteConfig)
        guiModule = BlacksmithGuiModule(this, suiteConfig)
        updateChecker = UpdateChecker(this, suiteConfig)

        setBonuses.start()

        val pm = server.pluginManager
        pm.registerEvents(identify, this)
        pm.registerEvents(setBonuses, this)
        pm.registerEvents(soulbind, this)
        pm.registerEvents(guiModule, this)
        pm.registerEvents(updateChecker, this)

        registerPlaceholders()
        OmniBlacksmithCommand(this).register()
        updateChecker.checkAsync()

        logger.info(
            "OmniBlacksmith v${pluginMeta.version} enabled: " +
                "${suiteConfig.gems.size} gem types, " +
                "${suiteConfig.identifyRarities.size} appraisal rarities, " +
                "${suiteConfig.armorSets.size} armor sets."
        )
    }

    override fun onDisable() {
        if (::setBonuses.isInitialized) {
            setBonuses.stop()
            setBonuses.clearAllOnline()
        }
        logger.info("OmniBlacksmith disabled.")
    }

    fun reload() {
        suiteConfig.load()
        setBonuses.start()
        logger.info("OmniBlacksmith reloaded.")
    }

    fun toggleModule(moduleKey: String, enabled: Boolean) {
        suiteConfig.setModuleEnabled(moduleKey, enabled)
        if (moduleKey.equals("set-bonuses", ignoreCase = true) && !enabled) {
            setBonuses.clearAllOnline()
        }
    }

    private fun registerPlaceholders() {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) return
        runCatching {
            OmniBlacksmithPlaceholderExpansion(
                pluginMeta.version,
                suiteConfig,
                starForge,
                gemSockets,
                setBonuses
            ).register()
            logger.info("Registered PlaceholderAPI expansion 'omniblacksmith'.")
        }.onFailure {
            logger.warning("Failed to register PlaceholderAPI expansion: ${it.message}")
        }
    }
}
