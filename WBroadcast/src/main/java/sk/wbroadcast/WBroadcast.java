package sk.wbroadcast;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * WBroadcast - automatic server-wide announcements across every world.
 * Settings live in config.yml, every text lives in lang/&lt;language&gt;.yml.
 * Requires PlaceholderAPI.
 */
public final class WBroadcast extends JavaPlugin {

    private static final String PERM_ADMIN = "wbroadcast.admin";
    private static final String PERM_SEND_ALL = "wbroadcast.send.*";
    private static final String[] BUNDLED_LANGUAGES = {"en", "sk", "cs", "es", "hu"};

    private static final Pattern HEX = Pattern.compile("&#([0-9a-fA-F]{6})");
    // Gradient: {#RRGGBB>}text{#RRGGBB<}  with optional middle stops {#RRGGBB<>}
    // (matched after escaping, where every "<" has become "\<")
    private static final Pattern GRADIENT = Pattern.compile("\\{#([0-9a-fA-F]{6})>}(.*?)\\{#([0-9a-fA-F]{6})\\\\<}");
    private static final Pattern GRADIENT_STOP = Pattern.compile("\\{#([0-9a-fA-F]{6})\\\\<>}");
    private static final Pattern COLOR_ONLY = Pattern.compile("&#[0-9a-fA-F]{6}|&[0-9a-fA-F]");
    private static final Pattern CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Map<Character, String> CODES = new HashMap<>();

    static {
        String[] colors = {"black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold",
                "gray", "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"};
        String keys = "0123456789abcdef";
        for (int i = 0; i < keys.length(); i++) CODES.put(keys.charAt(i), "<reset><" + colors[i] + ">");
        CODES.put('k', "<obfuscated>");
        CODES.put('l', "<bold>");
        CODES.put('m', "<strikethrough>");
        CODES.put('n', "<underlined>");
        CODES.put('o', "<italic>");
        CODES.put('r', "<reset>");
    }

    /** One entry from broadcasts.yml. */
    private record Broadcast(String id, boolean auto, String permission,
                             List<String> lines, Map<String, List<String>> translations) {
        List<String> linesFor(String lang) {
            List<String> t = translations.get(lang.toLowerCase(Locale.ROOT));
            return (t == null || t.isEmpty()) ? lines : t;
        }
    }

    // All broadcasts in file order, plus the IDs that take part in the automatic rotation
    private final LinkedHashMap<String, Broadcast> broadcasts = new LinkedHashMap<>();
    private final List<String> broadcastIds = new ArrayList<>();
    private final List<String> autoIds = new ArrayList<>();

    private YamlConfiguration lang;
    private YamlConfiguration fallbackLang;
    private String language = "en";

    private ScheduledTask task;
    private int index = 0;
    private int lastRandom = -1;
    private volatile long nextBroadcastAt = 0;
    private volatile String lastBroadcastId = "";

    // settings
    private boolean enabled, random, logToConsole, emptyLines;
    private long intervalSeconds;
    private String prefix = "";
    private String soundName;
    private float soundVolume, soundPitch;
    private Set<String> disabledWorlds = new HashSet<>();

    // player requirements / AFK
    private int minPlayers;
    private boolean countAfk, sendToAfk;
    private long afkAfterSeconds;
    private String afkPlaceholder;
    private Set<String> afkValues = new HashSet<>();

    // ------------------------------------------------------------------ lifecycle

    @Override
    public void onEnable() {
        if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            getLogger().severe("PlaceholderAPI is required but was not found! Download it from https://hangar.papermc.io/HelpChat/PlaceholderAPI");
            Bukkit.getPluginManager().disablePlugin(this);
            return;
        }

        saveDefaultConfig();
        saveBundledLanguages();
        loadAndStart();

        try {
            new WBroadcastExpansion(this).register();
        } catch (Throwable t) {
            getLogger().warning("Could not register %wbroadcast_...% placeholders: " + t.getMessage());
        }

        getLogger().info("Enabled. Language: " + language + ", broadcasts loaded: " + broadcasts.size());
    }

    @Override
    public void onDisable() {
        stopTask();
    }

    private void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        nextBroadcastAt = 0;
    }

    private void saveBundledLanguages() {
        for (String code : BUNDLED_LANGUAGES) {
            File file = new File(getDataFolder(), "lang/" + code + ".yml");
            if (!file.exists()) saveResource("lang/" + code + ".yml", false);
        }
        if (!new File(getDataFolder(), "broadcasts.yml").exists()) saveResource("broadcasts.yml", false);
    }

    // ------------------------------------------------------------------ loading

    private void loadAndStart() {
        stopTask();
        reloadConfig();
        FileConfiguration c = getConfig();

        enabled = c.getBoolean("enabled", true);
        language = c.getString("language", "en");
        if (language == null || language.isBlank()) language = "en";
        random = c.getBoolean("random", false);
        logToConsole = c.getBoolean("log-to-console", true);
        emptyLines = c.getBoolean("empty-lines", true);

        disabledWorlds = new HashSet<>();
        for (String w : c.getStringList("disabled-worlds")) disabledWorlds.add(w.toLowerCase(Locale.ROOT));

        soundName = c.getString("sound.name", "");
        soundVolume = (float) c.getDouble("sound.volume", 1.0);
        soundPitch = (float) c.getDouble("sound.pitch", 1.0);

        minPlayers = Math.max(0, (int) c.getLong("players.min-players", 1));
        countAfk = c.getBoolean("players.count-afk", false);
        sendToAfk = c.getBoolean("players.send-to-afk", true);
        afkAfterSeconds = Math.max(0, c.getLong("players.afk-after", 300));
        afkPlaceholder = c.getString("players.afk-placeholder", "");
        afkValues = new HashSet<>();
        for (String v : c.getStringList("players.afk-values")) afkValues.add(v.trim().toLowerCase(Locale.ROOT));

        saveBundledLanguages();   // recreate deleted files
        loadLanguage();
        loadBroadcasts();

        index = 0;
        lastRandom = -1;

        if (!enabled) {
            getLogger().info("Automatic broadcasts are disabled in config.yml.");
            return;
        }
        if (autoIds.isEmpty()) {
            getLogger().warning("No broadcasts with 'mode: auto' in broadcasts.yml - automatic rotation is off.");
            return;
        }

        intervalSeconds = Math.max(1, c.getLong("interval", 300));
        long delay = Math.max(1, c.getLong("start-delay", 60));
        nextBroadcastAt = System.currentTimeMillis() + delay * 1000L;
        task = Bukkit.getGlobalRegionScheduler().runAtFixedRate(this,
                t -> autoBroadcast(), delay * 20L, intervalSeconds * 20L);
    }

    private void loadLanguage() {
        // English defaults bundled in the jar - used for any missing message key
        fallbackLang = new YamlConfiguration();
        InputStream in = getResource("lang/en.yml");
        if (in != null) {
            fallbackLang = YamlConfiguration.loadConfiguration(new InputStreamReader(in, StandardCharsets.UTF_8));
        }

        File file = new File(getDataFolder(), "lang/" + language + ".yml");
        if (!file.exists()) {
            getLogger().warning("Language file lang/" + language + ".yml not found - falling back to English.");
            language = "en";
            file = new File(getDataFolder(), "lang/en.yml");
        }
        lang = YamlConfiguration.loadConfiguration(file);

        prefix = lang.getString("prefix", fallbackLang.getString("prefix", ""));
    }

    private void loadBroadcasts() {
        broadcasts.clear();
        broadcastIds.clear();
        autoIds.clear();

        YamlConfiguration file = YamlConfiguration.loadConfiguration(new File(getDataFolder(), "broadcasts.yml"));
        ConfigurationSection root = file.getConfigurationSection("broadcasts");
        if (root == null) {
            getLogger().warning("broadcasts.yml has no 'broadcasts:' section.");
            return;
        }

        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                getLogger().warning("Broadcast '" + id + "' is not configured correctly - skipped.");
                continue;
            }
            List<String> lines = readLines(s, "lines");
            if (lines.isEmpty()) {
                getLogger().warning("Broadcast '" + id + "' has no lines - skipped.");
                continue;
            }

            String mode = s.getString("mode", "auto");
            boolean auto = mode == null || !mode.trim().equalsIgnoreCase("manual");

            String perm = s.getString("permission", "");
            if (perm == null || perm.isBlank()) perm = "wbroadcast.send." + id.toLowerCase(Locale.ROOT);

            Map<String, List<String>> translations = new HashMap<>();
            ConfigurationSection tr = s.getConfigurationSection("translations");
            if (tr != null) {
                for (String code : tr.getKeys(false)) {
                    List<String> t = readLines(tr, code);
                    if (!t.isEmpty()) translations.put(code.toLowerCase(Locale.ROOT), t);
                }
            }

            broadcasts.put(id, new Broadcast(id, auto, perm.trim(), lines, translations));
            broadcastIds.add(id);
            if (auto) autoIds.add(id);
        }
    }

    private static List<String> readLines(ConfigurationSection s, String path) {
        if (s.isList(path)) return s.getStringList(path);
        String single = s.getString(path, "");
        return (single == null || single.isEmpty()) ? List.of() : List.of(single);
    }

    private boolean canSend(CommandSender sender, Broadcast b) {
        return sender.hasPermission(PERM_ADMIN) || sender.hasPermission(PERM_SEND_ALL)
                || sender.hasPermission(b.permission());
    }

    private boolean can(CommandSender sender, String sub) {
        return sender.hasPermission(PERM_ADMIN) || sender.hasPermission("wbroadcast." + sub);
    }

    // ------------------------------------------------------------------ players / AFK

    boolean isAfk(Player p) {
        if (afkAfterSeconds > 0 && p.getIdleDuration().getSeconds() >= afkAfterSeconds) return true;
        if (afkPlaceholder != null && !afkPlaceholder.isBlank()) {
            try {
                String value = PlaceholderAPI.setPlaceholders((OfflinePlayer) p, afkPlaceholder);
                if (value != null && afkValues.contains(value.trim().toLowerCase(Locale.ROOT))) return true;
            } catch (Throwable ignored) {
                // a broken expansion must never stop broadcasts
            }
        }
        return false;
    }

    int activePlayers() {
        int active = 0;
        for (Player p : Bukkit.getOnlinePlayers()) if (!isAfk(p)) active++;
        return active;
    }

    /** Players that count towards min-players (all, or only non-AFK). */
    int countedPlayers() {
        return countAfk ? Bukkit.getOnlinePlayers().size() : activePlayers();
    }

    // ------------------------------------------------------------------ broadcasting

    private void autoBroadcast() {
        nextBroadcastAt = System.currentTimeMillis() + intervalSeconds * 1000L;
        if (autoIds.isEmpty()) return;
        if (countedPlayers() < minPlayers) return;   // not enough players - skip, keep rotation position
        broadcast(pickNextId());
    }

    /** Next broadcast from the automatic rotation (only mode: auto). */
    private String pickNextId() {
        if (random && autoIds.size() > 1) {
            int i;
            do { i = ThreadLocalRandom.current().nextInt(autoIds.size()); } while (i == lastRandom);
            lastRandom = i;
            return autoIds.get(i);
        }
        if (index >= autoIds.size()) index = 0;
        String id = autoIds.get(index);
        index = (index + 1) % autoIds.size();
        return id;
    }

    private void broadcast(String id) {
        Broadcast b = broadcasts.get(id);
        if (b == null) return;
        List<String> lines = b.linesFor(language);
        lastBroadcastId = id;

        Collection<? extends Player> online = Bukkit.getOnlinePlayers();
        int max = Bukkit.getMaxPlayers();
        int count = online.size();
        int active = activePlayers();

        for (Player p : online) {
            String world = p.getWorld().getName();
            if (disabledWorlds.contains(world.toLowerCase(Locale.ROOT))) continue;
            if (!sendToAfk && isAfk(p)) continue;
            // Delivered on the player's own thread (Paper and Folia safe)
            p.getScheduler().run(this, t -> {
                if (emptyLines) p.sendMessage("");
                for (String line : lines) {
                    p.sendRichMessage(render(line, p, p.getName(), world, count, active, max));
                }
                if (emptyLines) p.sendMessage("");
                if (soundName != null && !soundName.isBlank()) {
                    p.playSound(p.getLocation(), soundName, soundVolume, soundPitch);
                }
            }, null);
        }

        if (logToConsole) {
            for (String line : lines) {
                Bukkit.getConsoleSender().sendRichMessage(render(line, null, "Console", "-", count, active, max));
            }
        }
    }

    // ------------------------------------------------------------------ text helpers

    /** Built-in placeholders -> PlaceholderAPI -> colours. */
    private String render(String raw, Player viewer, String name, String world, int online, int active, int max) {
        String text = raw
                .replace("{prefix}", prefix == null ? "" : prefix)
                .replace("{player}", name)
                .replace("{world}", world)
                .replace("{online}", String.valueOf(online))
                .replace("{active}", String.valueOf(active))
                .replace("{afk}", String.valueOf(Math.max(0, online - active)))
                .replace("{max}", String.valueOf(max));
        text = papi(viewer, text);
        return colorize(text);
    }

    private static String papi(Player viewer, String text) {
        if (text.indexOf('%') < 0) return text;
        try {
            String out = PlaceholderAPI.setPlaceholders((OfflinePlayer) viewer, text);
            return out == null ? text : out;
        } catch (Throwable t) {
            return text;
        }
    }

    /** Converts &amp; colour codes, &amp;#RRGGBB and gradients into the server's rich text format. */
    private static String colorize(String text) {
        // Placeholders from other plugins may return § codes - treat them like & codes
        text = text.replace('§', '&');
        // Escape so that only & codes are interpreted; "<" and "\" stay literal text
        text = text.replace("\\", "\\\\").replace("<", "\\<");
        text = applyGradients(text);
        text = HEX.matcher(text).replaceAll("<reset><#$1>");
        Matcher m = CODE.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            char code = Character.toLowerCase(m.group(1).charAt(0));
            m.appendReplacement(sb, Matcher.quoteReplacement(CODES.get(code)));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Turns {#AAAAAA>}text{#BBBBBB<} (with optional {#CCCCCC<>} stops) into a colour gradient. */
    private static String applyGradients(String text) {
        Matcher m = GRADIENT.matcher(text);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            List<String> stops = new ArrayList<>();
            stops.add("#" + m.group(1));
            Matcher mid = GRADIENT_STOP.matcher(m.group(2));
            StringBuilder inner = new StringBuilder();
            while (mid.find()) {
                stops.add("#" + mid.group(1));
                mid.appendReplacement(inner, "");
            }
            mid.appendTail(inner);
            stops.add("#" + m.group(3));
            // Colour codes inside a gradient would break it - keep only formatting (&l, &o, ...)
            String content = COLOR_ONLY.matcher(inner.toString()).replaceAll("");
            String replacement = "<reset><gradient:" + String.join(":", stops) + ">" + content + "</gradient>";
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** Reads a message from the active language file, falling back to bundled English. */
    private List<String> message(String key) {
        String path = "messages." + key;
        YamlConfiguration source = (lang != null && (lang.isList(path) || lang.getString(path, null) != null))
                ? lang : fallbackLang;
        if (source == null) return List.of(key);
        if (source.isList(path)) return source.getStringList(path);
        String value = source.getString(path, null);
        return value == null ? List.of(key) : List.of(value);
    }

    private void send(CommandSender to, String key, String... replacements) {
        Player viewer = to instanceof Player pl ? pl : null;
        for (String line : message(key)) {
            if (line.isEmpty()) continue;
            String out = line.replace("{prefix}", prefix == null ? "" : prefix);
            for (int i = 0; i + 1 < replacements.length; i += 2) {
                out = out.replace("{" + replacements[i] + "}", replacements[i + 1]);
            }
            to.sendRichMessage(colorize(papi(viewer, out)));
        }
    }

    // ------------------------------------------------------------------ data for PlaceholderAPI expansion

    long secondsUntilNext() {
        if (task == null || nextBroadcastAt == 0) return -1;
        return Math.max(0, (nextBroadcastAt - System.currentTimeMillis() + 999) / 1000);
    }

    boolean isRunning() { return task != null; }
    int broadcastCount() { return broadcasts.size(); }
    String lastBroadcastId() { return lastBroadcastId; }
    String language() { return language; }
    int minPlayers() { return minPlayers; }

    // ------------------------------------------------------------------ commands

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);

        // permission check per subcommand ("send" is checked per broadcast below)
        boolean allowed = switch (sub) {
            case "reload", "list", "next", "status" -> can(sender, sub);
            case "send" -> can(sender, "send") || sendableIds(sender).size() > 0;
            default -> hasAnyPermission(sender);   // help / unknown
        };
        if (!allowed) {
            send(sender, "no-permission");
            return true;
        }

        switch (sub) {
            case "reload" -> {
                loadAndStart();
                send(sender, "reloaded", "count", String.valueOf(broadcasts.size()),
                        "auto", String.valueOf(autoIds.size()), "language", language);
            }
            case "list" -> {
                if (broadcasts.isEmpty()) {
                    send(sender, "list-empty");
                    break;
                }
                send(sender, "list-header", "count", String.valueOf(broadcasts.size()),
                        "auto", String.valueOf(autoIds.size()),
                        "manual", String.valueOf(broadcasts.size() - autoIds.size()));
                for (Broadcast b : broadcasts.values()) {
                    send(sender, "list-entry", "id", b.id(),
                            "mode", message(b.auto() ? "mode-auto" : "mode-manual").get(0),
                            "lines", String.valueOf(b.linesFor(language).size()),
                            "permission", b.permission());
                }
            }
            case "send" -> {
                if (args.length < 2) {
                    send(sender, "send-usage", "label", label);
                    break;
                }
                Broadcast b = findBroadcast(args[1]);
                if (b == null) {
                    send(sender, "not-found", "id", args[1]);
                    break;
                }
                if (!canSend(sender, b)) {
                    send(sender, "no-permission-broadcast", "id", b.id(), "permission", b.permission());
                    break;
                }
                broadcast(b.id());
                send(sender, "sent", "id", b.id());
            }
            case "next" -> {
                if (autoIds.isEmpty()) {
                    send(sender, "no-auto");
                    break;
                }
                broadcast(pickNextId());
                send(sender, "sent-next");
            }
            case "status" -> {
                int online = Bukkit.getOnlinePlayers().size();
                int active = activePlayers();
                long next = secondsUntilNext();
                send(sender, "status",
                        "state", message(isRunning() ? "state-running" : "state-stopped").get(0),
                        "online", String.valueOf(online),
                        "active", String.valueOf(active),
                        "afk", String.valueOf(Math.max(0, online - active)),
                        "counted", String.valueOf(countedPlayers()),
                        "min", String.valueOf(minPlayers),
                        "next", next < 0 ? "-" : String.valueOf(next),
                        "last", lastBroadcastId.isEmpty() ? "-" : lastBroadcastId,
                        "count", String.valueOf(broadcasts.size()),
                        "auto", String.valueOf(autoIds.size()),
                        "manual", String.valueOf(broadcasts.size() - autoIds.size()),
                        "language", language);
            }
            case "help" -> send(sender, "help", "label", label);
            default -> send(sender, "unknown-command", "label", label);
        }
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (args.length == 1) {
            List<String> subs = new ArrayList<>();
            if (hasAnyPermission(sender)) subs.add("help");
            for (String s : List.of("reload", "list", "next", "status")) if (can(sender, s)) subs.add(s);
            if (!sendableIds(sender).isEmpty()) subs.add("send");
            return filter(subs, args[0]);
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("send")) return filter(sendableIds(sender), args[1]);
        return List.of();
    }

    private Broadcast findBroadcast(String id) {
        Broadcast b = broadcasts.get(id);
        if (b != null) return b;
        for (Broadcast x : broadcasts.values()) if (x.id().equalsIgnoreCase(id)) return x;
        return null;
    }

    private List<String> sendableIds(CommandSender sender) {
        List<String> out = new ArrayList<>();
        for (Broadcast b : broadcasts.values()) if (canSend(sender, b)) out.add(b.id());
        return out;
    }

    private boolean hasAnyPermission(CommandSender sender) {
        if (sender.hasPermission(PERM_ADMIN)) return true;
        for (String s : List.of("reload", "list", "next", "status")) if (can(sender, s)) return true;
        return !sendableIds(sender).isEmpty();
    }

    private static List<String> filter(List<String> options, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(lower)) out.add(o);
        return out;
    }
}
