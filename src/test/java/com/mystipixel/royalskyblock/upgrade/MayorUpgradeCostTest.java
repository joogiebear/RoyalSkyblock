package com.mystipixel.royalskyblock.upgrade;

import com.mystipixel.royalskyblock.currency.Cost;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

class MayorUpgradeCostTest {

    @Test
    void multiplierStaysBetweenTheMinimumAndFullPrice() {
        assertEquals(1.0, UpgradeManager.costMultiplier(1.0, 0.5));
        assertEquals(1.0, UpgradeManager.costMultiplier(1.6, 0.5), "a perk never raises the price");
        assertEquals(0.8, UpgradeManager.costMultiplier(0.8, 0.5));
        assertEquals(0.5, UpgradeManager.costMultiplier(0.05, 0.5));
        assertEquals(0.75, UpgradeManager.costMultiplier(0.5, 0.75));
        assertEquals(0.5, UpgradeManager.costMultiplier(0.1, 0.1), "config can't go deeper than half");
        assertEquals(1.0, UpgradeManager.costMultiplier(0.5, 2.0));
        assertEquals(0.5, UpgradeManager.costMultiplier(0.1, Double.NaN));
    }

    @Test
    void discountedPriceRoundsUp() {
        Cost base = new Cost("coins", 5000);
        assertSame(base, UpgradeManager.discounted(base, 1.0));
        assertEquals(new Cost("coins", 4250), UpgradeManager.discounted(base, 0.85));
        assertEquals(new Cost("coins", 2500), UpgradeManager.discounted(base, 0.5));
        assertEquals(new Cost("gems", 2), UpgradeManager.discounted(new Cost("gems", 3), 0.6));
        assertEquals(new Cost("coins", 6.18), UpgradeManager.discounted(new Cost("coins", 12.35), 0.5));
        Cost free = new Cost("coins", 0);
        assertSame(free, UpgradeManager.discounted(free, 0.5));
    }
}
