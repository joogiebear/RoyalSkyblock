package com.mystipixel.royalskyblock.bank;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MayorInterestTest {

    // 2% on everything up to 50M, max-interest 1M
    private static final BankLevel LEVEL = new BankLevel(1, "Wooden", 50_000_000.0, 2.0, 1_000_000.0,
            0.0, List.of(), List.of(new InterestTranche(0.0, 50_000_000.0, 2.0)));

    @Test
    void multiplierScalesTheRateAndMaxInterestStillCaps() {
        assertEquals(20_000.0, BankService.calculateInterest(1_000_000.0, LEVEL, 1.0), 1e-6);
        assertEquals(25_000.0, BankService.calculateInterest(1_000_000.0, LEVEL, 1.25), 1e-6);
        assertEquals(10_000.0, BankService.calculateInterest(1_000_000.0, LEVEL, 0.5), 1e-6);
        // 800k doubled is 1.6M, capped at the level's 1M
        assertEquals(1_000_000.0, BankService.calculateInterest(40_000_000.0, LEVEL, 2.0), 1e-6);
    }

    @Test
    void multiplierIsClampedToConfig() {
        assertEquals(2.0, BankService.clampInterestMultiplier(5.0, 2.0));
        assertEquals(1.25, BankService.clampInterestMultiplier(1.25, 2.0));
        assertEquals(1.5, BankService.clampInterestMultiplier(3.0, 1.5));
        assertEquals(0.5, BankService.clampInterestMultiplier(0.05, 2.0));
        assertEquals(1.0, BankService.clampInterestMultiplier(1.4, 0.7));
        assertEquals(2.0, BankService.clampInterestMultiplier(9.0, Double.NaN));
    }
}
