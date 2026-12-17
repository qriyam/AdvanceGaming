package com.advancegaming.app

import com.advancegaming.app.core.navigation.DeepLinks
import com.advancegaming.app.core.utils.Money
import com.advancegaming.app.domain.model.PayoutRules
import com.advancegaming.app.domain.model.ProfileRules
import org.junit.Assert.*
import org.junit.Test

class Step3Test {
    @Test fun deepLinksAllowOnlyKnownRoutes() {
        assertTrue(DeepLinks.isSafe("tournament/t1"))
        assertTrue(DeepLinks.isSafe("match/t5-m1"))
        assertTrue(DeepLinks.isSafe("leaderboard"))
        assertFalse(DeepLinks.isSafe("delete_account"))
        assertFalse(DeepLinks.isSafe("settings"))
        assertFalse(DeepLinks.isSafe("tournament/../delete_account"))
        assertFalse(DeepLinks.isSafe("https://evil.example"))
        assertFalse(DeepLinks.isSafe(null))
    }

    @Test fun moneyUsesMinorUnits() {
        assertEquals("BDT 500.00", Money.format(50_000, "BDT"))
        assertEquals("MYR 0.05", Money.format(5, "MYR"))
        assertEquals("BDT 12.30", Money.format(1_230, "BDT"))
    }

    @Test fun payoutNumberValidationAndMasking() {
        assertTrue(PayoutRules.validMobile("01712345678"))
        assertFalse(PayoutRules.validMobile("1712345678"))
        assertFalse(PayoutRules.validMobile("0171234567a"))
        assertEquals("•••••••5678", PayoutRules.mask("01712345678"))
        assertFalse(PayoutRules.mask("01712345678").contains("0171234"))
    }

    @Test fun profileValidation() {
        assertTrue(ProfileRules.validName("Al"))
        assertFalse(ProfileRules.validName(" A "))
        assertTrue(ProfileRules.validUid(""))
        assertTrue(ProfileRules.validUid("123456789"))
        assertFalse(ProfileRules.validUid("1234567"))
        assertFalse(ProfileRules.validUid("12345678901234"))
        assertFalse(ProfileRules.validUid("12345abc9"))
    }
}
