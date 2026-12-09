package com.salyvn.omniblacksmith

import com.salyvn.omniblacksmith.config.ForgeOdds
import com.salyvn.omniblacksmith.forge.ForgeOutcome
import com.salyvn.omniblacksmith.forge.StarForgeModule
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BlacksmithDomainEdgeTest {

    @Test
    fun starForgeProtectionScrollPreventsDestructionAndConsumesScroll() {
        val odds = ForgeOdds(level = 15, success = 0.20, downgrade = 0.30, destroy = 0.25)

        val protectedRoll = StarForgeModule.evaluateRoll(14, odds, roll = 0.30, protected = true)
        assertEquals(ForgeOutcome.PROTECTED, protectedRoll.outcome)
        assertTrue(protectedRoll.outcome != ForgeOutcome.DESTROY)
        assertTrue(protectedRoll.consumedProtection)
        assertEquals(14, protectedRoll.newLevel)
    }

    @Test
    fun starForgeZeroLevelNeverDowngradesBelowZero() {
        val odds = ForgeOdds(level = 1, success = 0.50, downgrade = 0.50, destroy = 0.0)
        val fail = StarForgeModule.evaluateRoll(0, odds, roll = 0.80, protected = false)
        assertEquals(0, fail.newLevel)
        assertFalse(fail.consumedProtection)
    }

    @Test
    fun starForgeGuaranteedSuccessAdvancesExactlyOneStar() {
        val odds = ForgeOdds(level = 3, success = 1.0, downgrade = 0.0, destroy = 0.0)
        val win = StarForgeModule.evaluateRoll(2, odds, roll = 0.999, protected = false)
        assertEquals(ForgeOutcome.SUCCESS, win.outcome)
        assertEquals(3, win.newLevel)
    }
}
