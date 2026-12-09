package com.salyvn.omniblacksmith

import com.salyvn.omniblacksmith.config.ArmorSetDefinition
import com.salyvn.omniblacksmith.config.ForgeOdds
import com.salyvn.omniblacksmith.config.GemDefinition
import com.salyvn.omniblacksmith.config.IdentifyRarity
import com.salyvn.omniblacksmith.config.SetTierBonus
import com.salyvn.omniblacksmith.forge.ForgeOutcome
import com.salyvn.omniblacksmith.forge.StarForgeModule
import com.salyvn.omniblacksmith.gem.GemSocketModule
import com.salyvn.omniblacksmith.gem.SocketedGem
import com.salyvn.omniblacksmith.identify.IdentifyModule
import com.salyvn.omniblacksmith.set.SetBonusModule
import com.salyvn.omniblacksmith.soulbind.SoulbindModule
import com.salyvn.omniblacksmith.util.GearKind
import com.salyvn.omniblacksmith.util.GearUtil
import org.bukkit.Material
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.util.UUID

class OmniBlacksmithTest {

    @Test
    fun starForgeOddsHandleSuccessDowngradeDestroyAndProtection() {
        val odds = ForgeOdds(level = 10, success = 0.40, downgrade = 0.30, destroy = 0.10)

        val win = StarForgeModule.evaluateRoll(9, odds, roll = 0.25, protected = false)
        assertEquals(ForgeOutcome.SUCCESS, win.outcome)
        assertEquals(10, win.newLevel)
        assertFalse(win.consumedProtection)

        val destroyed = StarForgeModule.evaluateRoll(9, odds, roll = 0.45, protected = false)
        assertEquals(ForgeOutcome.DESTROY, destroyed.outcome)
        assertEquals(0, destroyed.newLevel)

        val savedFromDestroy = StarForgeModule.evaluateRoll(9, odds, roll = 0.45, protected = true)
        assertEquals(ForgeOutcome.PROTECTED, savedFromDestroy.outcome)
        assertEquals(9, savedFromDestroy.newLevel)
        assertTrue(savedFromDestroy.consumedProtection)

        val downgraded = StarForgeModule.evaluateRoll(9, odds, roll = 0.65, protected = false)
        assertEquals(ForgeOutcome.DOWNGRADE, downgraded.outcome)
        assertEquals(8, downgraded.newLevel)

        val kept = StarForgeModule.evaluateRoll(9, odds, roll = 0.90, protected = true)
        assertEquals(ForgeOutcome.KEEP, kept.outcome)
        assertEquals(9, kept.newLevel)
        assertFalse(kept.consumedProtection)

        assertEquals(7.5, StarForgeModule.computeBonus(GearKind.WEAPON, 10, 0.75, 0.45), 1e-6)
        assertEquals(4.5, StarForgeModule.computeBonus(GearKind.ARMOR, 10, 0.75, 0.45), 1e-6)
    }

    @Test
    fun gemSocketTierScalingFusionChanceAndSerializationWork() {
        val ruby = GemDefinition(
            id = "RUBY",
            displayName = "Ruby",
            color = "&c",
            material = Material.RED_DYE,
            attributeName = "ATTACK_DAMAGE",
            statLabel = "Attack Damage",
            baseBonus = 1.0,
            perTierBonus = 0.6
        )
        assertEquals(1.0, ruby.bonusForTier(1), 1e-6)
        assertEquals(2.8, ruby.bonusForTier(4), 1e-6)

        assertEquals(0.85, GemSocketModule.fusionChance(1, 0.85, 0.12), 1e-6)
        assertEquals(0.61, GemSocketModule.fusionChance(3, 0.85, 0.12), 1e-6)
        assertEquals(0.10, GemSocketModule.fusionChance(10, 0.85, 0.12), 1e-6)

        val encoded = GemSocketModule.serializeSocketList(listOf(SocketedGem("RUBY", 2), SocketedGem("ONYX", 4)))
        assertEquals("RUBY:2;ONYX:4", encoded)
        val decoded = GemSocketModule.parseSocketList(encoded)
        assertEquals(2, decoded.size)
        assertEquals("RUBY", decoded[0].gemId)
        assertEquals(4, decoded[1].tier)
    }

    @Test
    fun identifyWeightedRarityRollSelectsExpectedTierAndBounds() {
        val rarities = listOf(
            IdentifyRarity("COMMON", 70, "Common", "&f", 0.5, 1.5, listOf("Worn")),
            IdentifyRarity("RARE", 25, "Rare", "&9", 2.0, 4.0, listOf("Runed", "Arcane")),
            IdentifyRarity("MYTHIC", 5, "Mythic", "&d", 7.0, 9.0, listOf("Celestial"))
        )

        val lowRoll = IdentifyModule.rollAppraisal(rarities, 0.10, 0.50, 0)
        assertEquals("COMMON", lowRoll.rarity.id)
        assertEquals(1.0, lowRoll.statBonus, 1e-6)
        assertEquals("Worn", lowRoll.prefix)

        val midRoll = IdentifyModule.rollAppraisal(rarities, 0.80, 1.0, 1)
        assertEquals("RARE", midRoll.rarity.id)
        assertEquals(4.0, midRoll.statBonus, 1e-6)
        assertEquals("Arcane", midRoll.prefix)

        val topRoll = IdentifyModule.rollAppraisal(rarities, 0.99, 0.0, 0)
        assertEquals("MYTHIC", topRoll.rarity.id)
        assertEquals(7.0, topRoll.statBonus, 1e-6)
    }

    @Test
    fun setBonusEvaluatorActivatesTwoAndFourPieceTiersCorrectly() {
        val sunforged = ArmorSetDefinition(
            id = "sunforged_vanguard",
            displayName = "Sunforged Vanguard",
            color = "&6",
            icon = Material.NETHERITE_CHESTPLATE,
            pieces = emptyList(),
            twoPiece = SetTierBonus("2pc", maxHealth = 4.0, attackDamage = 0.0, armor = 0.0, movementSpeed = 0.0, potionName = "", potionAmplifier = 0),
            fourPiece = SetTierBonus("4pc", maxHealth = 0.0, attackDamage = 3.5, armor = 2.0, movementSpeed = 0.0, potionName = "", potionAmplifier = 0)
        )
        val defs = mapOf(sunforged.id to sunforged)

        val twoEquipped = SetBonusModule.evaluateActiveSets(mapOf(sunforged.id to 2), defs)
        assertTrue(twoEquipped.first().twoPieceActive)
        assertFalse(twoEquipped.first().fourPieceActive)
        val sumTwo = SetBonusModule.sumTierBonuses(twoEquipped)
        assertEquals(4.0, sumTwo.maxHealth, 1e-6)
        assertEquals(0.0, sumTwo.attackDamage, 1e-6)

        val fourEquipped = SetBonusModule.evaluateActiveSets(mapOf(sunforged.id to 4), defs)
        assertTrue(fourEquipped.first().twoPieceActive)
        assertTrue(fourEquipped.first().fourPieceActive)
        val sumFour = SetBonusModule.sumTierBonuses(fourEquipped)
        assertEquals(4.0, sumFour.maxHealth, 1e-6)
        assertEquals(3.5, sumFour.attackDamage, 1e-6)
        assertEquals(2.0, sumFour.armor, 1e-6)
    }

    @Test
    fun soulbindAccessControlAndGearClassificationWork() {
        val owner = UUID.randomUUID()
        val stranger = UUID.randomUUID()
        assertTrue(SoulbindModule.canAccess(owner, owner, isAdmin = false))
        assertFalse(SoulbindModule.canAccess(stranger, owner, isAdmin = false))
        assertTrue(SoulbindModule.canAccess(stranger, owner, isAdmin = true))

        assertEquals(GearKind.WEAPON, GearUtil.classify(Material.NETHERITE_SWORD))
        assertEquals(GearKind.ARMOR, GearUtil.classify(Material.DIAMOND_CHESTPLATE))
        assertEquals(GearKind.OTHER, GearUtil.classify(Material.APPLE))
    }
}
