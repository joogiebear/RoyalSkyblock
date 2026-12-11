package com.mystipixel.royalskyblock.config;

import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.error.Mark;
import org.yaml.snakeyaml.error.MarkedYAMLException;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

/**
 * Strict YAML loading. {@code YamlConfiguration.loadConfiguration} turns a syntax error into an empty
 * config, which reads as "every value at its default": a typo then quietly lifts blocked commands or prices.
 * Here a broken file is an error the caller can act on (keep the last good values, refuse a reload).
 */
public final class YamlFiles {

    /** A file that could not be read or parsed. The message is one line: {@code "<file> line N: <problem>"}. */
    public static final class BadYamlException extends Exception {
        BadYamlException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // data folders holding worlds, archives or other plugins' files, not RoyalSkyblock config
    private static final Set<String> NOT_CONFIG = Set.of("trash", "slime-worlds", "extensions");

    private YamlFiles() {
    }

    /** Parse {@code file}; {@code label} names it in the error (e.g. {@code gamemodes/ironman.yml}). */
    public static YamlConfiguration load(File file, String label) throws BadYamlException {
        YamlConfiguration cfg = new YamlConfiguration();
        try {
            cfg.load(file);
        } catch (IOException e) {
            throw new BadYamlException(label + ": could not be read: " + e.getMessage(), e);
        } catch (InvalidConfigurationException e) {
            throw new BadYamlException(describe(label, e), e);
        }
        return cfg;
    }

    /** Parse YAML from a reader (a bundled resource); {@code label} names it in the error. */
    public static YamlConfiguration load(Reader reader, String label) throws BadYamlException {
        YamlConfiguration cfg = new YamlConfiguration();
        try {
            cfg.load(reader);
        } catch (IOException e) {
            throw new BadYamlException(label + ": could not be read: " + e.getMessage(), e);
        } catch (InvalidConfigurationException e) {
            throw new BadYamlException(describe(label, e), e);
        }
        return cfg;
    }

    /**
     * Every {@code .yml} under {@code dataFolder} that doesn't parse, as one-line problems, config.yml first.
     * Folders that hold worlds or archives are skipped.
     */
    public static List<String> problems(File dataFolder) {
        List<String> out = new ArrayList<>();
        Path root = dataFolder.toPath();
        File config = new File(dataFolder, "config.yml");
        if (config.isFile()) {
            check(config, "config.yml", out);
        }
        walk(dataFolder, root, out);
        return out;
    }

    private static void walk(File dir, Path root, List<String> out) {
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        Arrays.sort(children);
        for (File child : children) {
            if (child.isDirectory()) {
                if (!NOT_CONFIG.contains(child.getName())) {
                    walk(child, root, out);
                }
            } else if (child.getName().endsWith(".yml") && !child.getName().startsWith("_") && !(dir.toPath().equals(root)
                    && child.getName().equals("config.yml"))) {
                check(child, root.relativize(child.toPath()).toString().replace(File.separatorChar, '/'), out);
            }
        }
    }

    private static void check(File file, String label, List<String> out) {
        try {
            load(file, label);
        } catch (BadYamlException e) {
            out.add(e.getMessage());
        }
    }

    /** {@code "<label> line N: <problem>"} from a parse failure; the line is left out when unknown. */
    static String describe(String label, Throwable error) {
        MarkedYAMLException marked = null;
        for (Throwable t = error; t != null && marked == null; t = t.getCause()) {
            if (t instanceof MarkedYAMLException m) {
                marked = m;
            }
        }
        if (marked != null) {
            Mark mark = marked.getProblemMark() != null ? marked.getProblemMark() : marked.getContextMark();
            String problem = marked.getProblem() != null ? marked.getProblem() : marked.getContext();
            return label + (mark != null ? " line " + (mark.getLine() + 1) : "") + ": " + oneLine(problem);
        }
        Throwable cause = error.getCause() != null ? error.getCause() : error;
        return label + ": " + oneLine(cause.getMessage());
    }

    private static String oneLine(@Nullable String text) {
        if (text == null || text.isBlank()) {
            return "invalid YAML";
        }
        return text.strip().split("\\R", 2)[0];
    }
}
