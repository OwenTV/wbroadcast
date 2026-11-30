package sk.wbroadcast.velocity;

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.ServerConnection;
import com.velocitypowered.api.scheduler.ScheduledTask;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.slf4j.Logger;
import org.yaml.snakeyaml.Yaml;
import sk.wbroadcast.common.TextFormat;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * WBroadcast for Velocity - network-wide announcements on every backend server.
 * Loaded by Velocity through velocity-plugin.json; never loaded on Paper.
 */
public final class WBroadcastVelocity {

    private static final String PERM_ADMIN = "wbroadcast.admin";
    private static final String PERM_SEND_ALL = "wbroadcast.send.*";
    private static final String[] BUNDLED_LANGUAGES = {"en", "sk", "cs", "es", "hu"};
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private record Broadcast(String id, boolean auto, String permission, List<String> lines,
                             Map<String, List<String>> translations, Set<String> servers, Set<String> excludeServers) {
        List<String> linesFor(String lang) {
            List<String> t = translations.get(lang.toLowerCase(Locale.ROOT));
            return (t == null || t.isEmpty()) ? lines : t;
        }

        boolean allowedOn(String server) {
            String s = server.toLowerCase(Locale.ROOT);
            if (excludeServers.contains(s)) return false;
            return servers.isEmpty() || servers.contains(s);
        }
    }

    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDir;

    private final LinkedHashMap<String, Broadcast> broadcasts = new LinkedHashMap<>();
    private final List<String> autoIds = new ArrayList<>();

    private Map<String, Object> lang = Map.of();
    private Map<String, Object> fallbackLang = Map.of();
    private String language = "en";
    private String prefix = "";

    private ScheduledTask task;
    private int index = 0;
    private int lastRandom = -1;
    private volatile long nextBroadcastAt = 0;
    private volatile String lastBroadcastId = "";

    private boolean enabled, random, logToConsole, emptyLines;
    private long intervalSeconds;
    private int minPlayers;
    private Sound sound;
    private Set<String> disabledServers = new HashSet<>();

    @Inject
    public WBroadcastVelocity(ProxyServer proxy, Logger logger, @DataDirectory Path dataDir) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDir = dataDir;
    }

    // ------------------------------------------------------------------ lifecycle

    @Subscribe
    public void onProxyInitialize(ProxyInitializeEvent event) {
        loadAndStart();
        CommandMeta meta = proxy.getCommandManager().metaBuilder("wbroadcast").aliases("wbc").plugin(this).build();
        proxy.getCommandManager().register(meta, new BroadcastCommand());
        logger.info("Enabled on Velocity. Language: {}, broadcasts: {} ({} auto)", language, broadcasts.size(), autoIds.size());
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        stopTask();
    }

    private synchronized void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        nextBroadcastAt = 0;
    }

    // ------------------------------------------------------------------ files

    private void saveDefaults() {
        copyDefault("velocity-config.yml", "config.yml");
        copyDefault("broadcasts.yml", "broadcasts.yml");
        for (String code : BUNDLED_LANGUAGES) copyDefault("lang/" + code + ".yml", "lang/" + code + ".yml");
    }

    private void copyDefault(String resource, String target) {
        Path out = dataDir.resolve(target);
        if (Files.exists(out)) return;
        try (InputStream in = getClass().getResourceAsStream("/" + resource)) {
            if (in == null) return;
            Files.createDirectories(out.getParent());
            Files.copy(in, out);
        } catch (IOException e) {
            logger.warn("Could not create {}: {}", target, e.getMessage());
        }
    }

    private Map<String, Object> loadYaml(Path path) {
        if (!Files.exists(path)) return Map.of();
        try (Reader r = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            return asMap(new Yaml().load(r));
        } catch (Exception e) {
            logger.error("Could not read {}: {}", dataDir.relativize(path), e.getMessage());
            return Map.of();
        }
    }

    private Map<String, Object> loadYamlResource(String resource) {
        try (InputStream in = getClass().getResourceAsStream("/" + resource)) {
            if (in == null) return Map.of();
            return asMap(new Yaml().load(new InputStreamReader(in, StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return Map.of();
        }
    }

    // ------------------------------------------------------------------ yaml helpers

    @SuppressWarnings("unchecked")
    private static Map<String, Object> asMap(Object o) {
        if (!(o instanceof Map<?, ?> m)) return Map.of();
        Map<String, Object> out = new LinkedHashMap<>();
        for (Map.Entry<?, ?> e : m.entrySet()) out.put(String.valueOf(e.getKey()), e.getValue());
        return out;
    }

    private static Object get(Map<String, Object> root, String path) {
        Object cur = root;
        for (String part : path.split("\\.")) {
            if (!(cur instanceof Map<?, ?>)) return null;
            cur = asMap(cur).get(part);
        }
        return cur;
    }

    private static String str(Map<String, Object> root, String path, String def) {
        Object o = get(root, path);
        return o == null ? def : String.valueOf(o);
    }

    private static boolean bool(Map<String, Object> root, String path, boolean def) {
        Object o = get(root, path);
        return o instanceof Boolean b ? b : o == null ? def : Boolean.parseBoolean(String.valueOf(o));
    }

    private static double num(Map<String, Object> root, String path, double def) {
        Object o = get(root, path);
        if (o instanceof Number n) return n.doubleValue();
        try {
            return o == null ? def : Double.parseDouble(String.valueOf(o));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static List<String> lines(Object o) {
        if (o instanceof List<?> l) {
            List<String> out = new ArrayList<>();
            for (Object x : l) if (x != null) out.add(String.valueOf(x));
            return out;
        }
        if (o == null) return List.of();
        String s = String.valueOf(o);
        return s.isEmpty() ? List.of() : List.of(s);
    }

    private static Set<String> lowerSet(Object o) {
        Set<String> out = new HashSet<>();
        for (String s : lines(o)) out.add(s.trim().toLowerCase(Locale.ROOT));
        return out;
    }

    // ------------------------------------------------------------------ loading

    private synchronized void loadAndStart() {
        stopTask();
        saveDefaults();
        Map<String, Object> c = loadYaml(dataDir.resolve("config.yml"));

        enabled = bool(c, "enabled", true);
        language = str(c, "language", "en").trim();
        if (language.isEmpty()) language = "en";
        intervalSeconds = Math.max(1, (long) num(c, "interval", 300));
        long delay = Math.max(1, (long) num(c, "start-delay", 60));
        random = bool(c, "random", false);
        minPlayers = Math.max(0, (int) num(c, "min-players", 1));
        logToConsole = bool(c, "log-to-console", true);
        emptyLines = bool(c, "empty-lines", true);
        disabledServers = lowerSet(get(c, "disabled-servers"));

        sound = null;
        String soundName = str(c, "sound.name", "").trim();
        if (!soundName.isEmpty()) {
            try {
                String[] parts = soundName.toLowerCase(Locale.ROOT).split(":", 2);
                Key key = parts.length == 2 ? Key.key(parts[0], parts[1]) : Key.key("minecraft", parts[0]);
                sound = Sound.sound(key, Sound.Source.MASTER,
                        (float) num(c, "sound.volume", 1.0), (float) num(c, "sound.pitch", 1.0));
            } catch (Throwable t) {
                logger.warn("Invalid sound '{}' - sound disabled.", soundName);
            }
        }

        loadLanguage();
        loadBroadcasts();
        index = 0;
        lastRandom = -1;

        if (!enabled) {
            logger.info("Automatic broadcasts are disabled in config.yml.");
            return;
        }
        if (autoIds.isEmpty()) {
            logger.warn("No broadcasts with 'mode: auto' in broadcasts.yml - automatic rotation is off.");
            return;
        }
        nextBroadcastAt = System.currentTimeMillis() + delay * 1000L;
        task = proxy.getScheduler().buildTask(this, this::autoBroadcast)
                .delay(delay, TimeUnit.SECONDS)
                .repeat(intervalSeconds, TimeUnit.SECONDS)
                .schedule();
    }

    private void loadLanguage() {
        fallbackLang = loadYamlResource("lang/en.yml");
        Path file = dataDir.resolve("lang").resolve(language + ".yml");
        if (!Files.exists(file)) {
            logger.warn("Language file lang/{}.yml not found - falling back to English.", language);
            language = "en";
            file = dataDir.resolve("lang").resolve("en.yml");
        }
        lang = loadYaml(file);
        prefix = str(lang, "prefix", str(fallbackLang, "prefix", ""));
    }

    private void loadBroadcasts() {
        broadcasts.clear();
        autoIds.clear();
        Map<String, Object> root = asMap(get(loadYaml(dataDir.resolve("broadcasts.yml")), "broadcasts"));
        if (root.isEmpty()) {
            logger.warn("broadcasts.yml has no broadcasts.");
            return;
        }
        for (Map.Entry<String, Object> e : root.entrySet()) {
            String id = e.getKey();
            Map<String, Object> s = asMap(e.getValue());
            List<String> lines = lines(s.get("lines"));
            if (lines.isEmpty()) {
                logger.warn("Broadcast '{}' has no lines - skipped.", id);
                continue;
            }
            boolean auto = !"manual".equalsIgnoreCase(String.valueOf(s.getOrDefault("mode", "auto")).trim());
            String perm = String.valueOf(s.getOrDefault("permission", "")).trim();
            if (perm.isEmpty() || perm.equals("null")) perm = "wbroadcast.send." + id.toLowerCase(Locale.ROOT);

            Map<String, List<String>> translations = new HashMap<>();
            for (Map.Entry<String, Object> t : asMap(s.get("translations")).entrySet()) {
                List<String> tl = lines(t.getValue());
                if (!tl.isEmpty()) translations.put(t.getKey().toLowerCase(Locale.ROOT), tl);
            }

            broadcasts.put(id, new Broadcast(id, auto, perm, lines, translations,
                    lowerSet(s.get("servers")), lowerSet(s.get("exclude-servers"))));
            if (auto) autoIds.add(id);
        }
    }

    // ------------------------------------------------------------------ broadcasting

    private void autoBroadcast() {
        nextBroadcastAt = System.currentTimeMillis() + intervalSeconds * 1000L;
        if (autoIds.isEmpty()) return;
        if (proxy.getPlayerCount() < minPlayers) return;   // not enough players - keep rotation position
        broadcast(pickNextId());
    }

    private synchronized String pickNextId() {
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
        lastBroadcastId = id;
        List<String> lines = b.linesFor(language);

        Collection<Player> players = proxy.getAllPlayers();
        int online = players.size();
        int max = proxy.getConfiguration().getShowMaxPlayers();

        for (Player p : players) {
            Optional<ServerConnection> conn = p.getCurrentServer();
            if (conn.isEmpty()) continue;   // still connecting
            String server = conn.get().getServerInfo().getName();
            if (disabledServers.contains(server.toLowerCase(Locale.ROOT)) || !b.allowedOn(server)) continue;
            int serverOnline = conn.get().getServer().getPlayersConnected().size();

            if (emptyLines) p.sendMessage(Component.empty());
            for (String line : lines) {
                p.sendMessage(render(line, p.getUsername(), server, online, serverOnline, max));
            }
            if (emptyLines) p.sendMessage(Component.empty());
            if (sound != null) {
                try {
                    p.playSound(sound, Sound.Emitter.self());
                } catch (Throwable ignored) {
                    // old client or unsupported - never break the broadcast
                }
            }
        }

        if (logToConsole) {
            for (String line : lines) {
                proxy.getConsoleCommandSource().sendMessage(render(line, "Console", "-", online, 0, max));
            }
        }
    }

    // ------------------------------------------------------------------ text

    private Component render(String raw, String player, String server, int online, int serverOnline, int max) {
        String text = raw
                .replace("{prefix}", prefix)
                .replace("{player}", player)
                .replace("{server}", server)
                .replace("{world}", server)
                .replace("{online}", String.valueOf(online))
                .replace("{server_online}", String.valueOf(serverOnline))
                .replace("{active}", String.valueOf(online))
                .replace("{afk}", "0")
                .replace("{max}", String.valueOf(max));
        return MM.deserialize(TextFormat.colorize(text));
    }

    private List<String> message(String key) {
        String path = "messages." + key;
        Object v = get(lang, path);
        if (v == null) v = get(fallbackLang, path);
        List<String> out = lines(v);
        return out.isEmpty() ? List.of(key) : out;
    }

    private void send(CommandSource to, String key, String... replacements) {
        for (String line : message(key)) {
            if (line.isEmpty()) continue;
            String out = line.replace("{prefix}", prefix);
            for (int i = 0; i + 1 < replacements.length; i += 2) {
                out = out.replace("{" + replacements[i] + "}", replacements[i + 1]);
            }
            to.sendMessage(MM.deserialize(TextFormat.colorize(out)));
        }
    }

    // ------------------------------------------------------------------ permissions

    private boolean can(CommandSource s, String sub) {
        return s.hasPermission(PERM_ADMIN) || s.hasPermission("wbroadcast." + sub);
    }

    private boolean canSend(CommandSource s, Broadcast b) {
        return s.hasPermission(PERM_ADMIN) || s.hasPermission(PERM_SEND_ALL) || s.hasPermission(b.permission());
    }

    private List<String> sendableIds(CommandSource s) {
        List<String> out = new ArrayList<>();
        for (Broadcast b : broadcasts.values()) if (canSend(s, b)) out.add(b.id());
        return out;
    }

    private boolean hasAnyPermission(CommandSource s) {
        if (s.hasPermission(PERM_ADMIN)) return true;
        for (String sub : List.of("reload", "list", "next", "status")) if (can(s, sub)) return true;
        return !sendableIds(s).isEmpty();
    }

    private Broadcast findBroadcast(String id) {
        Broadcast b = broadcasts.get(id);
        if (b != null) return b;
        for (Broadcast x : broadcasts.values()) if (x.id().equalsIgnoreCase(id)) return x;
        return null;
    }

    private long secondsUntilNext() {
        if (task == null || nextBroadcastAt == 0) return -1;
        return Math.max(0, (nextBroadcastAt - System.currentTimeMillis() + 999) / 1000);
    }

    // ------------------------------------------------------------------ command

    private final class BroadcastCommand implements SimpleCommand {

        @Override
        public void execute(Invocation invocation) {
            CommandSource sender = invocation.source();
            String[] args = invocation.arguments();
            String label = invocation.alias();
            String sub = args.length == 0 ? "help" : args[0].toLowerCase(Locale.ROOT);

            boolean allowed = switch (sub) {
                case "reload", "list", "next", "status" -> can(sender, sub);
                case "send" -> can(sender, "send") || !sendableIds(sender).isEmpty();
                default -> hasAnyPermission(sender);
            };
            if (!allowed) {
                send(sender, "no-permission");
                return;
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
                        return;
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
                        return;
                    }
                    Broadcast b = findBroadcast(args[1]);
                    if (b == null) {
                        send(sender, "not-found", "id", args[1]);
                        return;
                    }
                    if (!canSend(sender, b)) {
                        send(sender, "no-permission-broadcast", "id", b.id(), "permission", b.permission());
                        return;
                    }
                    broadcast(b.id());
                    send(sender, "sent", "id", b.id());
                }
                case "next" -> {
                    if (autoIds.isEmpty()) {
                        send(sender, "no-auto");
                        return;
                    }
                    broadcast(pickNextId());
                    send(sender, "sent-next");
                }
                case "status" -> {
                    long next = secondsUntilNext();
                    send(sender, "status-proxy",
                            "state", message(task != null ? "state-running" : "state-stopped").get(0),
                            "language", language,
                            "count", String.valueOf(broadcasts.size()),
                            "auto", String.valueOf(autoIds.size()),
                            "manual", String.valueOf(broadcasts.size() - autoIds.size()),
                            "last", lastBroadcastId.isEmpty() ? "-" : lastBroadcastId,
                            "next", next < 0 ? "-" : String.valueOf(next),
                            "online", String.valueOf(proxy.getPlayerCount()),
                            "servers", String.valueOf(proxy.getAllServers().size()),
                            "min", String.valueOf(minPlayers));
                }
                case "help" -> send(sender, "help", "label", label);
                default -> send(sender, "unknown-command", "label", label);
            }
        }

        @Override
        public List<String> suggest(Invocation invocation) {
            CommandSource sender = invocation.source();
            String[] args = invocation.arguments();
            if (args.length <= 1) {
                List<String> subs = new ArrayList<>();
                if (hasAnyPermission(sender)) subs.add("help");
                for (String s : List.of("reload", "list", "next", "status")) if (can(sender, s)) subs.add(s);
                if (!sendableIds(sender).isEmpty()) subs.add("send");
                return filter(subs, args.length == 0 ? "" : args[0]);
            }
            if (args.length == 2 && args[0].equalsIgnoreCase("send")) return filter(sendableIds(sender), args[1]);
            return List.of();
        }
    }

    private static List<String> filter(List<String> options, String input) {
        String lower = input.toLowerCase(Locale.ROOT);
        List<String> out = new ArrayList<>();
        for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(lower)) out.add(o);
        return out;
    }
}
