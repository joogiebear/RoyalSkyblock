package com.mystipixel.royalskyblock.bank;

import org.bukkit.plugin.java.JavaPlugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// A YAML typo in bank.yml keeps the levels in use; at startup the bank stays off rather than run on defaults.
class BankLevelManagerReloadTest {

    private static final String GOOD = "levels:\n  1:\n    max-balance: 1000\n  2:\n    max-balance: 5000\n"
            + "    upgrade-cost:\n      money: 250\n";
    private static final String BROKEN = "levels:\n  1:\n    max-balance: 1000\n   2: [\n";

    @TempDir
    Path dir;
    private JavaPlugin plugin;

    @BeforeEach
    void setUp() {
        plugin = mock(JavaPlugin.class);
        when(plugin.getDataFolder()).thenReturn(dir.toFile());
        when(plugin.getLogger()).thenReturn(Logger.getLogger("BankLevelManagerReloadTest"));
    }

    private void bank(String text) throws IOException {
        Files.writeString(dir.resolve("bank.yml"), text);
    }

    @Test
    void aBrokenFileOnReloadKeepsTheLevels() throws IOException {
        bank(GOOD);
        BankLevelManager levels = new BankLevelManager(plugin);
        bank(BROKEN);
        levels.reload();
        assertEquals(250.0, levels.getNextLevel(1).orElseThrow().upgradeMoneyCost());
        assertEquals(5000.0, levels.effectiveLevel(2).maxBalance());
    }

    @Test
    void aBrokenFileAtStartupLeavesTheBankOff() throws IOException {
        bank(BROKEN);
        assertTrue(new BankLevelManager(plugin).isEmpty());
    }
}
