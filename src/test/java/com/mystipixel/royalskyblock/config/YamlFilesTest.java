package com.mystipixel.royalskyblock.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// A broken file is an error naming the file and line, not an empty config.
class YamlFilesTest {

    @TempDir
    Path dir;

    private File write(String name, String text) throws IOException {
        Path file = dir.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
        return file.toFile();
    }

    @Test
    void aTypoIsAnErrorWithItsLine() throws IOException {
        File file = write("gamemodes/ironman.yml", "display-name: x\nblocked-commands:\n  - ah\n  pay: [\n");
        YamlFiles.BadYamlException error = assertThrows(YamlFiles.BadYamlException.class,
                () -> YamlFiles.load(file, "gamemodes/ironman.yml"));
        assertTrue(error.getMessage().startsWith("gamemodes/ironman.yml line "), error.getMessage());
        assertEquals(1, error.getMessage().lines().count(), "one line, no stack trace");
    }

    @Test
    void aGoodFileLoads() throws Exception {
        File file = write("bank.yml", "levels:\n  1:\n    max-balance: 100\n");
        assertEquals(100.0, YamlFiles.load(file, "bank.yml").getDouble("levels.1.max-balance"));
    }

    @Test
    void problemsListsEveryBrokenConfigFileConfigFirstAndSkipsWorldFolders() throws IOException {
        write("config.yml", "world:\n  prefix: \"island_\n");
        write("bank.yml", "levels: {}\n");
        write("upgrades/size.yml", "tiers:\n\t1: x\n");
        write("trash/archive.yml", "::: not config");
        List<String> problems = YamlFiles.problems(dir.toFile());
        assertEquals(2, problems.size(), problems.toString());
        assertTrue(problems.get(0).startsWith("config.yml line "), problems.get(0));
        assertTrue(problems.get(1).startsWith("upgrades/size.yml line "), problems.get(1));
    }
}
