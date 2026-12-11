package com.mystipixel.royalskyblock.message;

import com.mystipixel.royalskyblock.RoyalSkyblockPlugin;
import com.mystipixel.royalskyblock.util.Text;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Loads every player-facing string from eco's {@code lang.yml}, with {@code %token%} placeholders.
 * Keys sit under {@code messages:}; callers pass the short key ({@code island.created}). A legacy
 * messages.yml is migrated on first start ({@link #migrateLegacyMessages()}).
 *
 * <p>{@link #send} prepends the configured prefix (chat feedback); {@link #sendPlain} does not
 * (headers, multi-line help, warnings).
 */
public final class MessageManager {

    // every RoyalSkyblock string is nested under this root of eco's lang file
    private static final String ROOT = "messages.";

    private static final String LEGACY_FILE = "messages.yml";

    private final RoyalSkyblockPlugin plugin;
    // the jar's lang.yml, loaded on first use; only read for renamed keys (see RenamedKeys)
    private volatile YamlConfiguration bundled;

    public MessageManager(RoyalSkyblockPlugin plugin) {
        this.plugin = plugin;
        migrateLegacyMessages();
    }

    /** No-op: eco reloads lang.yml itself before handleReload() runs. */
    public void reload() {
    }

    // One-time migration from messages.yml: copies every value into lang.yml under messages. (keeping
    // customised text) and renames the old file to messages.yml.migrated.
    private void migrateLegacyMessages() {
        File legacy = new File(plugin.getDataFolder(), LEGACY_FILE);
        if (!legacy.isFile()) {
            return;
        }
        YamlConfiguration old = YamlConfiguration.loadConfiguration(legacy);
        int moved = 0;
        for (String key : old.getKeys(true)) {
            if (old.isConfigurationSection(key)) {
                continue;                        // only leaves carry text
            }
            Object value = old.get(key);
            if (value != null) {
                plugin.getLangYml().set(ROOT + key, value);
                moved++;
            }
        }
        try {
            plugin.getLangYml().save();
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save lang.yml while migrating messages.yml: " + e.getMessage());
            return;                              // leave messages.yml in place so the next start retries
        }
        File migrated = new File(plugin.getDataFolder(), LEGACY_FILE + ".migrated");
        if (!legacy.renameTo(migrated)) {
            plugin.getLogger().warning("Migrated messages.yml into lang.yml but could not rename the old "
                    + "file; delete " + LEGACY_FILE + " by hand or it will migrate again next start.");
            return;
        }
        plugin.getLogger().info("Migrated " + moved + " message(s) from messages.yml into lang.yml. "
                + "The old file is kept as " + LEGACY_FILE + ".migrated.");
    }

    public String prefix() {
        String prefix = plugin.getLangYml().getStringOrNull(ROOT + "prefix");
        return prefix != null ? prefix : "&6&lRoyalSkyblock &8» &r";
    }

    /** The raw string for a key (with {@code %token%} substitution), or a visible missing marker. */
    public String raw(String key, String... placeholders) {
        String value = RenamedKeys.resolve(key, k -> plugin.getLangYml().getStringOrNull(ROOT + k),
                k -> bundled().getString(ROOT + k));
        if (value == null) {
            value = bundled().getString(ROOT + key); // a key newer than the server's lang.yml
        }
        return apply(value != null ? value : "&c<missing:" + key + ">", placeholders);
    }

    private YamlConfiguration bundled() {
        YamlConfiguration loaded = bundled;
        if (loaded == null) {
            loaded = new YamlConfiguration();
            InputStream in = plugin.getResource("lang.yml");
            if (in != null) {
                loaded = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
            }
            bundled = loaded;
        }
        return loaded;
    }

    public String raw(Reason reason) {
        return raw(reason.key(), reason.placeholders());
    }

    /** A list key (multi-line help), each line with {@code %token%} substitution; empty when missing. */
    public List<String> lines(String key, String... placeholders) {
        List<String> value = plugin.getLangYml().getStringsOrNull(ROOT + key);
        List<String> out = new ArrayList<>();
        if (value != null) {
            for (String line : value) {
                out.add(apply(line, placeholders));
            }
        }
        return out;
    }

    /** Send with the prefix. {@code placeholders} are token/value pairs: {@code "player", name}. */
    public void send(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(Text.color(prefix() + raw(key, placeholders)));
    }

    public void send(CommandSender sender, Reason reason) {
        send(sender, reason.key(), reason.placeholders());
    }

    /** Send without the prefix: for headers, help lines, and multi-line blocks. */
    public void sendPlain(CommandSender sender, String key, String... placeholders) {
        sender.sendMessage(Text.color(raw(key, placeholders)));
    }

    /** Send each line of a list key without the prefix. */
    public void sendLines(CommandSender sender, String key, String... placeholders) {
        for (String line : lines(key, placeholders)) {
            sender.sendMessage(Text.color(line));
        }
    }

    /**
     * Send a coop invite with clickable {@code [Accept]}/{@code [Deny]} buttons, labelled from
     * {@code coop.invite-accept-button} / {@code -deny-button}.
     */
    public void sendInvite(Player target, String inviterName) {
        Component base = Text.color(prefix() + raw("coop.invite-received", "player", inviterName));
        Component accept = Text.color(raw("coop.invite-accept-button"))
                .clickEvent(ClickEvent.runCommand("/is accept"))
                .hoverEvent(HoverEvent.showText(Text.color(raw("coop.invite-accept-hover"))));
        Component deny = Text.color(raw("coop.invite-deny-button"))
                .clickEvent(ClickEvent.runCommand("/is deny"))
                .hoverEvent(HoverEvent.showText(Text.color(raw("coop.invite-deny-hover"))));
        target.sendMessage(base.append(Component.space()).append(accept)
                .append(Component.space()).append(deny));
    }

    private String apply(String value, String... placeholders) {
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            value = value.replace("%" + placeholders[i] + "%", placeholders[i + 1]);
        }
        return value;
    }
}
